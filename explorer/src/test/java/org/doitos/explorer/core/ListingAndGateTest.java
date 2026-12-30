// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ListingAndGateTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static List<String> names(List<Listing.Item> items) {
        List<String> out = new ArrayList<>();
        for (Listing.Item i : items) out.add(i.name);
        return out;
    }

    @Test
    public void sortHiddenAndSearch() throws IOException {
        File root = tmp.getRoot();
        tmp.newFile("file10");
        tmp.newFile("file2");
        tmp.newFile(".secret-file");
        tmp.newFolder("zfolder");
        tmp.newFolder(Trash.DIR_NAME);
        assertEquals(List.of("zfolder", "file2", "file10"),
                names(Listing.list(root, false, Listing.SortKey.NAME, false)));
        assertEquals(List.of("zfolder", "file10", "file2", ".secret-file"),
                names(Listing.list(root, true, Listing.SortKey.NAME, true)));
        assertEquals(List.of("file10"),
                names(Listing.search(root, "FILE1", false, 10, Progress.NONE)));
        assertEquals(1, Listing.search(root, "file", false, 1, Progress.NONE).size());
        assertNull(Listing.list(new File(root, "nothing"), false, Listing.SortKey.NAME, false));
    }

    @Test
    public void historyGoesBackAndForward() {
        History<String> h = new History<>("a");
        h.go("b");
        h.back();
        assertEquals("a", h.current());
        h.forward();
        assertEquals("b", h.current());
        h.back();
        h.go("c");
        assertFalse(h.canForward());
    }

    @Test
    public void onlyAShownAdultMayInstall() {
        assertFalse(InstallGate.mayInstall(InstallGate.currentAccount()));
        assertFalse(InstallGate.mayInstall(InstallGate.Account.CHILD));
        assertFalse(InstallGate.mayInstall(InstallGate.Account.UNKNOWN));
        assertFalse(InstallGate.mayInstall(null));
    }

    private File zip(String name, String entry) throws IOException {
        File f = tmp.newFile(name);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(f.toPath()))) {
            z.putNextEntry(new ZipEntry(entry));
            z.closeEntry();
        }
        return f;
    }

    @Test
    public void packagesAreFoundByNameAndByContent() throws IOException {
        assertTrue(InstallGate.isPackage(tmp.newFile("app.APK")));
        assertTrue(InstallGate.isPackage(tmp.newFile("bundle.xapk")));
        assertTrue(InstallGate.isPackage(zip("renamed.txt", "AndroidManifest.xml")));
        assertFalse(InstallGate.isPackage(zip("photos.zip", "a.jpg")));
        assertTrue(InstallGate.isPackage(zip("bundle.zip", "inner/base.APK")));
        assertTrue(InstallGate.isPackage(zip("plain.bin", "x.apk")));
        File broken = tmp.newFile("broken.bin");
        Files.write(broken.toPath(), new byte[] {'P', 'K', 3, 4});
        assertTrue(InstallGate.isPackage(broken));
        assertFalse(InstallGate.isPackage(tmp.newFile("notes.txt")));
    }
}
