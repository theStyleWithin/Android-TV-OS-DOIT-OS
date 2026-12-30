// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

/** DOIT OS is offline and ships no browser, and this app must not be able to install anything. */
public class ManifestTest {
    @Test
    public void onlyFileAccessIsRequested() throws Exception {
        NodeList nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/AndroidManifest.xml")).getDocumentElement()
                .getChildNodes();
        List<String> permissions = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element e
                    && e.getTagName().startsWith("uses-permission")) {
                permissions.add(e.getAttribute("android:name"));
            }
        }
        // In particular: no INTERNET and no REQUEST_INSTALL_PACKAGES.
        assertEquals(List.of("android.permission.MANAGE_EXTERNAL_STORAGE"), permissions);
    }

    @Test
    public void noWebLinksOrWebCodeInTheSource() throws IOException {
        try (Stream<Path> files = Files.walk(new File("src/main/java").toPath())) {
            for (Path p : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                String code = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                for (String banned : new String[] {"http:", "https:", "android.webkit.WebView",
                        "java.net.", "ACTION_WEB_SEARCH", "CATEGORY_APP_BROWSER",
                        "PackageInstaller", "ACTION_INSTALL_PACKAGE"}) {
                    assertFalse(p + " contains " + banned, code.contains(banned));
                }
            }
        }
    }
}
