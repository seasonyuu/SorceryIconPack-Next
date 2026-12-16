import com.google.gson.GsonBuilder
import org.w3c.dom.Element
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

private val json = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()

private fun File.writeJson(value: Any) {
    parentFile.mkdirs()
    writeText(json.toJson(value) + "\n")
}

fun digest(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
    .digest(bytes).joinToString("") { "%02x".format(it) }

// The reference release is a fixture. Never overwrite maintained icons during re-import.
fun main(args: Array<String>) {
    val apk = File(args[0])
    require(digest(apk.readBytes()) == "fc34dd189ab4dac1e70c237fd83d930b15e43d550f16cca18ec57d5da7960629")
    val output = File(args[1])
    output.deleteRecursively()
    val actions = sortedMapOf<String, String>()
    val calendars = sortedMapOf<String, String>()
    val components = sortedMapOf<String, String>()
    val hashes = sortedMapOf<String, String>()
    val changes = mutableListOf<String>()
    ZipFile(apk).use { zip ->
        val factory = DocumentBuilderFactory.newInstance()
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        val entries = zip.getInputStream(zip.getEntry("assets/appfilter.xml")).use {
            factory.newDocumentBuilder().parse(it).documentElement.childNodes
        }
        for (i in 0 until entries.length) {
            val item = entries.item(i) as? Element ?: continue
            val key = item.getAttribute("component").removePrefix("ComponentInfo{").removeSuffix("}")
            val calendar = item.tagName == "calendar"
            val target = when {
                calendar -> calendars
                key.startsWith(":") -> actions
                else -> components
            }
            val value = if (calendar) item.getAttribute("prefix") else item.getAttribute("drawable")
            // PackageUtil used Map.put in document order, so the last match wins.
            val old = target.put(key, if (key == ":CONTACTS") "contacts" else value)
            if (old != null && old != value) changes += "$key: $old -> $value"
        }
        output.resolve("png").mkdirs()
        zip.entries().asSequence().filter { it.name.startsWith("res/drawable-nodpi-v4/") }.forEach {
            val id = it.name.substringAfterLast('/').substringBeforeLast('.')
            require(id.matches(Regex("[a-z0-9_]+")) && id !in hashes)
            val bytes = zip.getInputStream(it).use { input -> input.readBytes() }
            output.resolve("png/$id.png").writeBytes(bytes)
            hashes[id] = digest(bytes)
        }
    }
    require(hashes.size == 1764 && hashes.keys.containsAll(components.values))
    val byIcon = components.entries.groupBy({ it.value }, { it.key })
    for (id in hashes.keys) {
        val record = linkedMapOf<String, Any>(
            "name" to id.replace('_', ' ').replaceFirstChar { it.uppercase() },
            "components" to byIcon[id].orEmpty()
        )
        if (id == "_readme") record["hidden"] = true
        output.resolve("mappings/$id.json").writeJson(record)
    }
    output.resolve("special/actions.json").writeJson(actions)
    output.resolve("special/calendars.json").writeJson(calendars)
    output.resolve("special/original-sha256.json").writeJson(hashes)
    output.resolve("releases/4.6.8012.json").writeJson(mapOf("added" to listOf("telegram_x", "telegram_beta")))
    println("Imported ${hashes.size} images, ${components.size} components, ${calendars.size} calendars, ${actions.size} actions")
    println("Corrected :CONTACTS contracts -> contacts. Conflicts resolved by last entry:")
    changes.forEach(::println)
}
