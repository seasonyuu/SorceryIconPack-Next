import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CatalogTest {
    @get:Rule val temp = TemporaryFolder()

    private fun fixture(): File {
        val dir = temp.newFolder()
        for (path in listOf("png", "mappings", "special", "releases")) dir.resolve(path).mkdirs()
        for (path in listOf("special/actions", "special/calendars", "special/original-sha256", "releases/test"))
            dir.resolve("$path.json").writeText("{}")
        File("../icons/png/telegram.png").copyTo(dir.resolve("png/demo.png"))
        dir.resolve("mappings/demo.json").writeText("""{"name":"Demo","components":["demo.app/demo.Main"]}""")
        return dir
    }

    @Test fun minimalContributionAndRepeatableOutput() {
        val dir = fixture()
        val out = temp.newFolder()
        val catalog = Catalog(dir, "test")
        catalog.generate(out)
        fun snapshot() = out.walk().filter { it.isFile }.associate { it.relativeTo(out) to digest(it.readBytes()) }
        val first = snapshot()
        assertTrue(out.resolve("assets/appfilter.xml").readText().contains("ComponentInfo{demo.app/demo.Main}"))
        catalog.generate(out)
        assertEquals(first, snapshot())
    }

    @Test fun invalidInputs() {
        val dir = fixture()
        fun rejected() = assertThrows(IllegalArgumentException::class.java) { Catalog(dir, "test") }
        dir.resolve("png/demo.png").copyTo(dir.resolve("png/second.png"))
        rejected()
        dir.resolve("mappings/demo.json").copyTo(dir.resolve("mappings/second.json"))
        rejected()
        dir.resolve("mappings/second.json").writeText("""{"name":"B","components":[],"variantOf":"absent"}""")
        rejected()
        dir.resolve("mappings/second.json").writeText("""{"name":"B","components":[]}""")
        dir.resolve("special/calendars.json").writeText("""{"demo.app/demo.Main":"day_"}""")
        rejected()
        dir.resolve("special/calendars.json").writeText("{}")
        dir.resolve("png/second.png").writeText("not a PNG")
        rejected()
    }
}
