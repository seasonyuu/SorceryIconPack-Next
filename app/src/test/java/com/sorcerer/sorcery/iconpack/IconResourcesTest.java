package com.sorcerer.sorcery.iconpack;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.nio.file.Files;

import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.Assert.*;

public class IconResourcesTest {
    private static final File MAIN = new File("../packtools/build/generated/icons");

    @Test
    public void launcherMappingsStayInSync() throws Exception {
        for (String name : new String[]{"appfilter.xml", "drawable.xml"}) {
            byte[] assets = Files.readAllBytes(new File(MAIN, "assets/" + name).toPath());
            assertArrayEquals(name, assets, Files.readAllBytes(new File(MAIN, "res/xml/" + name).toPath()));
            if (name.equals("appfilter.xml")) {
                assertArrayEquals(assets, Files.readAllBytes(new File(MAIN, "res/raw/" + name).toPath()));
            }
        }
    }

    @Test
    public void launcherIconsAndCalendarDaysResolve() throws Exception {
        for (String name : new String[]{"appfilter.xml", "drawable.xml"}) {
            NodeList nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(new File(MAIN, "res/xml/" + name)).getElementsByTagName("*");
            for (int i = 0; i < nodes.getLength(); i++) {
                Element item = (Element) nodes.item(i);
                if (item.hasAttribute("drawable")) {
                    R.drawable.class.getField(item.getAttribute("drawable"));
                }
                if (item.getTagName().equals("calendar")) {
                    for (int day = 1; day <= 31; day++) {
                        R.drawable.class.getField(item.getAttribute("prefix") + day);
                    }
                }
            }
        }
    }
}
