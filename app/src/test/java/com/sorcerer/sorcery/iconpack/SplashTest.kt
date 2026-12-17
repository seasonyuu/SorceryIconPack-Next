package com.sorcerer.sorcery.iconpack

import android.app.UiModeManager
import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class SplashTest {
    @Test fun appearanceOverridesCanBeCleared() {
        assertEquals(UiModeManager.MODE_NIGHT_YES, platformNightMode(AppCompatDelegate.MODE_NIGHT_YES))
        assertEquals(UiModeManager.MODE_NIGHT_NO, platformNightMode(AppCompatDelegate.MODE_NIGHT_NO))
        assertEquals(UiModeManager.MODE_NIGHT_AUTO, platformNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM))
    }

    @Test fun animatedTreeEndsOnTheStaticArtwork() {
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        fun elements(resource: String, tag: String): List<Element> {
            val nodes = parser.parse(File("src/main/res/$resource.xml")).getElementsByTagName(tag)
            return List(nodes.length) { nodes.item(it) as Element }
        }
        val tree = elements("drawable/ic_splash_tree", "*").associateBy { it.getAttribute("android:name") }
        val animation = elements("drawable-v23/tree_growth", "animated-vector").single()
        assertEquals("@drawable/ic_splash_tree", animation.getAttribute("android:drawable"))
        val targets = elements("drawable-v23/tree_growth", "target")
        assertTrue(targets.isNotEmpty())
        for (target in targets) {
            val name = target.getAttribute("android:name")
            val part = tree.getValue(name)
            val animator = target.getAttribute("android:animation").substringAfter('/')
            val root = elements("animator-v23/$animator", "objectAnimator").single()
            assertEquals("500", root.getAttribute("android:duration"))
            val properties = root.getElementsByTagName("propertyValuesHolder")
            for (index in 0 until properties.length) {
                val holder = properties.item(index) as Element
                val property = holder.getAttribute("android:propertyName")
                val frames = holder.getElementsByTagName("keyframe")
                val last = frames.item(frames.length - 1) as Element
                val default = if (property == "translateY") 0f else 1f
                val expected = part.getAttribute("android:$property").toFloatOrNull() ?: default
                assertEquals("$name.$property", expected, last.getAttribute("android:value").toFloat(), 0f)
            }
        }
    }
}
