import com.google.gson.Gson
import com.google.gson.JsonObject
import java.io.File
import javax.imageio.ImageIO

private val gson = Gson()
private val idPattern = Regex("[a-z][a-z0-9_]*")
private val component = Regex("""[\w.]+/[\w.$-]+""")

private fun File.obj() = gson.fromJson(readText(), JsonObject::class.java)
private fun JsonObject.strings(key: String): List<String> =
    get(key)?.asJsonArray?.map { require(it.asJsonPrimitive.isString); it.asString } ?: emptyList()

private fun File.inputs(ext: String) = listFiles()!!.filterNot { it.name.startsWith(".") }
    .onEach { require(it.isFile && it.extension == ext) { "Unexpected input: $it" } }
    .associateBy { it.nameWithoutExtension }.toSortedMap()

private fun checkImage(file: File, original: String?) {
    val bytes = file.readBytes()
    require(bytes.take(8) == listOf<Byte>(-119, 80, 78, 71, 13, 10, 26, 10)) { "Not PNG: $file" }
    if (digest(bytes) == original) return
    ImageIO.createImageInputStream(file).use { input ->
        val reader = ImageIO.getImageReadersByFormatName("png").next()
        try {
            reader.input = input
            require(reader.getWidth(0) == 256 && reader.getHeight(0) == 256) { "Expected 256x256: $file" }
            val image = reader.read(0)
            require(image.colorModel.hasAlpha() && (0..255).any { y ->
                (0..255).any { x -> image.getRGB(x, y) ushr 24 < 255 }
            }) { "Expected transparent PNG: $file" }
        } finally {
            reader.dispose()
        }
    }
}

class Catalog(private val root: File, version: String) {
    private val images = root.resolve("png").inputs("png")
    private val files = root.resolve("mappings").inputs("json")
    private val actions = root.resolve("special/actions.json").obj().entrySet()
    private val calendars = root.resolve("special/calendars.json").obj().entrySet()
    private val release = root.resolve("releases/$version.json").obj()
    private val added = release.strings("added")
    private val updated = release.strings("updated")
    private val visible = sortedMapOf<String, JsonObject>()
    private val targets = sortedMapOf<String, String>()

    init {
        val hashes = root.resolve("special/original-sha256.json").obj()
        require(images.keys == files.keys) {
            "Missing mapping: ${images.keys - files.keys}, missing PNG: ${files.keys - images.keys}"
        }
        for ((id, file) in files) {
            try {
                require(id == "_readme" || idPattern.matches(id)) { "Invalid ID" }
                checkImage(images.getValue(id), hashes[id]?.asString)
                val row = file.obj()
                require(row.keySet().all { it in setOf("name","components","aliases","category","variantOf","hidden") })
                require(row["name"].asJsonPrimitive.isString && row["name"].asString.isNotBlank())
                require(row.has("components"))
                require(row.strings("aliases").none(String::isBlank))
                for (key in listOf("category", "variantOf")) {
                    row[key]?.let { require(it.asJsonPrimitive.isString && idPattern.matches(it.asString)) }
                }
                row["hidden"]?.let { require(it.asJsonPrimitive.isBoolean) }
                for (c in row.strings("components")) {
                    require(component.matches(c)) { "Invalid component $c" }
                    require(c !in targets) { "$c already mapped by ${targets[c]}" }
                    targets[c] = id
                }
                if (row["hidden"]?.asBoolean != true) {
                    row.addProperty("id", id)
                    visible[id] = row
                }
            } catch (e: Exception) {
                throw IllegalArgumentException("$file: ${e.message}", e)
            }
        }
        visible.forEach { (id, icon) ->
            icon["variantOf"]?.asString?.let { parent ->
                require(parent in visible && !visible.getValue(parent).has("variantOf")) { "$id: invalid variantOf $parent" }
            }
        }
        for ((action, id) in actions) {
            require(action.matches(Regex(":[A-Z0-9_]+")) && id.asString in images) { "Invalid $action" }
        }
        for ((c, prefix) in calendars) {
            require(component.matches(c) && idPattern.matches(prefix.asString))
            for (day in 1..31) require(prefix.asString + day in images) { "Missing $prefix day $day" }
        }
        val changes = added + updated
        require(changes.distinct().size == changes.size && visible.keys.containsAll(changes)) { "Invalid release IDs" }
    }

    fun report() = "${images.size} PNG, ${visible.size} visible, ${targets.size} components, " +
        "${actions.size} actions, ${calendars.map { it.value }.distinct().size} calendar sets"

    fun generate(out: File) {
        fun write(path: String, value: String) {
            val dest = out.resolve(path)
            dest.parentFile.mkdirs()
            dest.writeText(value)
        }
        fun xml(body: String) = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n$body</resources>\n"
        val filter = xml(buildString {
            fun item(key: String, id: String) = appendLine("    <item component=\"$key\" drawable=\"$id\"/>")
            actions.sortedBy { it.key }.forEach { item(it.key, it.value.asString) }
            calendars.sortedBy { it.key }.forEach { (c, prefix) ->
                appendLine("    <calendar component=\"ComponentInfo{$c}\" prefix=\"${prefix.asString}\"/>")
            }
            targets.forEach { (c, id) -> item("ComponentInfo{$c}", id) }
        })
        val drawer = StringBuilder("    <version>1</version>\n")
        val array = StringBuilder()
        fun start(key: String) = array.appendLine("    <string-array name=\"$key\" translatable=\"false\">")
        fun entry(text: String) = array.appendLine("        <item>$text</item>")
        start("icon_pack_new")
        for ((label, ids) in listOf("added" to added, "updated" to updated)) {
            if (ids.isNotEmpty()) entry("@string/icon_label_$label")
            ids.forEach { entry(it) }
        }
        array.appendLine("    </string-array>")
        start("icon_pack")
        visible.keys.groupBy { if (it.matches(Regex("a[0-9].*"))) "*" else it.first().uppercase() }
            .toSortedMap().forEach { (letter, ids) ->
                drawer.appendLine("    <category title=\"$letter\"/>")
                entry("**$letter**")
                for (id in ids) {
                    drawer.appendLine("    <item drawable=\"$id\"/>")
                    entry(id)
                }
            }
        array.appendLine("    </string-array>")
        out.deleteRecursively()
        for ((id, png) in images) png.copyTo(out.resolve("res/drawable-nodpi/$id.png"))
        for (folder in listOf("assets", "res/xml")) {
            write("$folder/appfilter.xml", filter)
            write("$folder/drawable.xml", xml(drawer.toString()))
        }
        write("res/raw/appfilter.xml", filter)
        write("res/values/icon_pack.xml", xml(array.toString()))
        write("assets/icons.json", gson.toJson(visible.values))
    }
}

fun main(args: Array<String>) {
    val catalog = Catalog(File(args[0]), args[1])
    println(catalog.report())
    if (args.size == 3) catalog.generate(File(args[2]))
}
