// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipsTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File zipWith(File dir, String... names) throws IOException {
        File f = new File(dir, "in.zip");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(f.toPath()))) {
            for (String name : names) {
                z.putNextEntry(new ZipEntry(name));
                z.write(1);
                z.closeEntry();
            }
        }
        return f;
    }

    @Test
    public void roundTripWithoutOverwriting() throws IOException {
        File dir = tmp.newFolder("d");
        File source = new File(dir, "a");
        new File(source, "sub").mkdirs();
        Files.write(new File(source, "sub/f").toPath(), "x".getBytes(StandardCharsets.UTF_8));
        File zip = Zips.zip(List.of(source), dir, "a.zip", Progress.NONE);
        assertEquals("a (1).zip",
                Zips.zip(List.of(source), dir, "a.zip", Progress.NONE).getName());
        File out = Zips.unzip(zip, dir, Progress.NONE);
        assertEquals("a (1)", out.getName());
        assertEquals("x", new String(Files.readAllBytes(new File(out, "a/sub/f").toPath()),
                StandardCharsets.UTF_8));
    }

    @Test
    public void badNamesRejectTheWholeZip() throws IOException {
        String[] bad = {"../evil", "a/../../evil", "/tmp/evil", "..\\evil", "a//b", "./a",
                "..", ".doit-trash/files/x"};
        for (String name : bad) {
            File dir = tmp.newFolder();
            File zip = zipWith(dir, "fine", name);
            assertThrows(name, IOException.class, () -> Zips.unzip(zip, dir, Progress.NONE));
            assertEquals(name, 1, dir.list().length);
            assertFalse(new File(tmp.getRoot(), "evil").exists());
        }
    }

    @Test
    public void twoEntriesForOneFileFail() throws IOException {
        File dir = tmp.newFolder();
        File zip = zipWith(dir, "a/", "a");
        assertThrows(IOException.class, () -> Zips.unzip(zip, dir, Progress.NONE));
        assertEquals(1, dir.list().length);
    }

    @Test
    public void zippingAFolderIntoItselfIsRefused() throws IOException {
        File dir = tmp.newFolder("d");
        assertThrows(IOException.class,
                () -> Zips.zip(List.of(dir), dir, "d.zip", Progress.NONE));
    }

    @Test
    public void tooManyItemsFoldersOrEmptyFilesMakeNothing() throws IOException {
        File dir = tmp.newFolder();
        File zip = new File(dir, "in.zip");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(zip.toPath()))) {
            for (String name : new String[] {"d/", "e/f/g", "empty"}) {
                z.putNextEntry(new ZipEntry(name));
                z.closeEntry();
            }
        }
        // Three folders (d, e, e/f) and two empty files.
        assertThrows(IOException.class,
                () -> Zips.unzip(zip, dir, Progress.NONE, 2, 100));
        assertThrows(IOException.class,
                () -> Zips.unzip(zip, dir, Progress.NONE, 100, 4));
        assertEquals(1, dir.list().length);
        Zips.unzip(zip, dir, Progress.NONE, 100, 5);
        assertEquals(2, dir.list().length);
    }
}
