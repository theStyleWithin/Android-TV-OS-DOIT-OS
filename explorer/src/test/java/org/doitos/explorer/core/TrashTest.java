// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class TrashTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File root;
    private Trash trash;

    @Before
    public void setUp() throws IOException {
        root = tmp.newFolder("volume");
        trash = new Trash(root);
    }

    private File write(String path, String text) throws IOException {
        File f = new File(root, path);
        Files.createDirectories(f.getParentFile().toPath());
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    public void putAndRestore() throws IOException {
        File f = write("d/f.txt", "x");
        trash.put(f);
        assertFalse(f.exists());
        assertEquals(f.getCanonicalFile(), trash.list().get(0).original.getCanonicalFile());
        assertEquals(f.getCanonicalFile(), trash.restore(trash.list().get(0)).getCanonicalFile());
        assertTrue(trash.list().isEmpty());
    }

    @Test
    public void restoreNeverOverwrites() throws IOException {
        File f = write("f.txt", "old");
        trash.put(f);
        write("f.txt", "new");
        File back = trash.restore(trash.list().get(0));
        assertEquals("f (1).txt", back.getName());
        assertEquals("new", new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    public void editedRecordCannotEscapeTheVolume() throws IOException {
        trash.put(write("f.txt", "x"));
        File record = new File(root, Trash.DIR_NAME + "/info").listFiles()[0];
        for (String bad : new String[] {"../evil.txt", "/etc/evil", "a/../../evil"}) {
            Files.write(record.toPath(), ("path=" + bad).getBytes(StandardCharsets.UTF_8));
            assertNull(bad, trash.list().get(0).original);
        }
        File back = trash.restore(trash.list().get(0));
        assertEquals("Restored", back.getParentFile().getName());
        assertTrue(Paths2.isInside(root, back));
    }

    @Test
    public void refusesTheVolumeItselfTheTrashAndOutsiders() throws IOException {
        trash.put(write("f.txt", "x"));
        File outside = tmp.newFile("outside");
        for (File f : new File[] {root, new File(root, Trash.DIR_NAME), outside}) {
            assertThrows(IOException.class, () -> trash.put(f));
        }
        assertTrue(outside.exists());
    }

    @Test
    public void deletingForeverDoesNotFollowLinks() throws IOException {
        File keep = tmp.newFolder("keep");
        Files.write(new File(keep, "safe").toPath(), new byte[] {1});
        File folder = write("d/f", "x").getParentFile();
        Files.createSymbolicLink(new File(folder, "link").toPath(), keep.toPath());
        trash.put(folder);
        trash.deleteForever(trash.list().get(0), Progress.NONE);
        assertTrue(trash.list().isEmpty());
        assertTrue(new File(keep, "safe").exists());
    }

    @Test
    public void linkedTrashFoldersAreNotUsed() throws IOException {
        for (String which : new String[] {"", "files", "info"}) {
            File volume = tmp.newFolder();
            Trash t = new Trash(volume);
            File first = new File(volume, "first");
            Files.write(first.toPath(), new byte[] {1});
            t.put(first);
            Trash.Entry entry = t.list().get(0);

            File linked = new File(new File(volume, Trash.DIR_NAME), which);
            File moved = new File(tmp.newFolder(), "moved");
            Files.move(linked.toPath(), moved.toPath());
            Files.createSymbolicLink(linked.toPath(), moved.toPath());

            assertTrue(which, t.list().isEmpty());
            File second = new File(volume, "second");
            Files.write(second.toPath(), new byte[] {2});
            assertThrows(which, IOException.class, () -> t.put(second));
            assertThrows(which, IOException.class, () -> t.deleteForever(entry, Progress.NONE));
            assertThrows(which, IOException.class, () -> t.restore(entry));
            assertTrue(second.exists());
            assertTrue(entry.file.exists());
        }
    }
}
