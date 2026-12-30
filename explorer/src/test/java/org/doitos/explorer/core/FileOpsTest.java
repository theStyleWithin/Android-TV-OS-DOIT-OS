// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class FileOpsTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File root;
    private Trash trash;
    private FileOps ops;
    private final FileOps.Conflicts unexpected = (s, e) -> {
        throw new AssertionError("asked about " + e);
    };

    @Before
    public void setUp() throws IOException {
        root = tmp.newFolder("volume");
        trash = new Trash(root);
        ops = new FileOps(file -> trash);
    }

    private File write(String path, String text) throws IOException {
        File f = new File(root, path);
        Files.createDirectories(f.getParentFile().toPath());
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private File dir(String path) {
        File f = new File(root, path);
        f.mkdirs();
        return f;
    }

    private void assertNoParts(File folder) {
        for (String name : folder.list()) {
            assertFalse(name, name.startsWith(Paths2.PART_PREFIX));
        }
    }

    /** A move as between two drives, where a rename is not possible. */
    private class OtherDrive extends FileOps {
        OtherDrive() {
            super(file -> trash);
        }

        @Override
        protected boolean tryRename(File source, File target) {
            return false;
        }
    }

    @Test
    public void copyKeepsSourceAndMakesTheSameFiles() throws IOException {
        write("a/sub/one.txt", "one");
        dir("a/empty");
        File dest = dir("dest");
        FileOps.Result r = ops.transfer(List.of(new File(root, "a")), dest, false, unexpected,
                Progress.NONE);
        assertEquals(List.of(), r.errors);
        assertEquals("one", read(new File(dest, "a/sub/one.txt")));
        assertTrue(new File(dest, "a/empty").isDirectory());
        assertTrue(new File(root, "a/sub/one.txt").exists());
        assertNoParts(dest);
    }

    @Test
    public void skipAndCancelChangeNothing() throws IOException {
        File source = write("s/f.txt", "new");
        write("d/f.txt", "old");
        for (FileOps.Choice choice : new FileOps.Choice[] {FileOps.Choice.SKIP,
                FileOps.Choice.CANCEL}) {
            ops.transfer(List.of(source), dir("d"), true, (s, e) -> choice, Progress.NONE);
            assertEquals("old", read(new File(root, "d/f.txt")));
            assertEquals("new", read(source));
        }
    }

    @Test
    public void keepBothNumbersTheNewOne() throws IOException {
        File source = write("s/f.txt", "new");
        write("d/f.txt", "old");
        ops.transfer(List.of(source), dir("d"), false, (s, e) -> FileOps.Choice.KEEP_BOTH,
                Progress.NONE);
        assertEquals("old", read(new File(root, "d/f.txt")));
        assertEquals("new", read(new File(root, "d/f (1).txt")));
    }

    @Test
    public void replaceSendsTheOldOneToTrash() throws IOException {
        File source = write("s/f.txt", "new");
        write("d/f.txt", "old");
        FileOps.Result r = ops.transfer(List.of(source), dir("d"), true,
                (s, e) -> FileOps.Choice.REPLACE, Progress.NONE);
        assertEquals(List.of(), r.errors);
        assertEquals("new", read(new File(root, "d/f.txt")));
        assertFalse(source.exists());
        assertEquals(1, trash.list().size());
        assertEquals("old", read(trash.list().get(0).file));
    }

    @Test
    public void replaceWithoutTrashChangesNothing() throws IOException {
        File source = write("s/f.txt", "new");
        write("d/f.txt", "old");
        FileOps.Result r = new FileOps(file -> null).transfer(List.of(source), dir("d"), true,
                (s, e) -> FileOps.Choice.REPLACE, Progress.NONE);
        assertEquals(1, r.errors.size());
        assertEquals("old", read(new File(root, "d/f.txt")));
        assertEquals("new", read(source));
        assertNoParts(dir("d"));
    }

    @Test
    public void replacingAFolderThatHoldsTheSourceIsRefused() throws IOException {
        File source = write("d/x/x", "keep");
        FileOps.Result r = ops.transfer(List.of(source), dir("d"), true,
                (s, e) -> FileOps.Choice.REPLACE, Progress.NONE);
        assertEquals(1, r.errors.size());
        assertEquals("keep", read(source));
    }

    @Test
    public void folderCannotGoIntoItself() throws IOException {
        write("a/one.txt", "one");
        for (File dest : new File[] {new File(root, "a"), dir("a/b")}) {
            FileOps.Result r = ops.transfer(List.of(new File(root, "a")), dest, true, unexpected,
                    Progress.NONE);
            assertEquals(1, r.errors.size());
        }
        assertEquals("one", read(new File(root, "a/one.txt")));
    }

    @Test
    public void movingOntoItselfDoesNothing() throws IOException {
        File source = write("s/f.txt", "same");
        FileOps.Result r = ops.transfer(List.of(source), dir("s"), true, unexpected,
                Progress.NONE);
        assertEquals(1, r.skipped);
        assertEquals("same", read(source));
    }

    @Test
    public void moveAcrossDrivesRemovesTheSource() throws IOException {
        write("a/sub/one.txt", "one");
        File dest = dir("dest");
        FileOps.Result r = new OtherDrive().transfer(List.of(new File(root, "a")), dest, true,
                unexpected, Progress.NONE);
        assertEquals(List.of(), r.errors);
        assertEquals("one", read(new File(dest, "a/sub/one.txt")));
        assertFalse(new File(root, "a").exists());
    }

    @Test
    public void badCopyKeepsTheSource() throws IOException {
        write("a/one.txt", "one");
        File dest = dir("dest");
        FileOps broken = new OtherDrive() {
            @Override
            protected void verify(File d, long length, byte[] digest, Progress p)
                    throws IOException {
                Files.write(d.toPath(), new byte[] {0});
                super.verify(d, length, digest, p);
            }
        };
        FileOps.Result r = broken.transfer(List.of(new File(root, "a")), dest, true, unexpected,
                Progress.NONE);
        assertEquals(1, r.errors.size());
        assertEquals("one", read(new File(root, "a/one.txt")));
        assertEquals(0, dest.list().length);
    }

    @Test
    public void filesChangedOrAddedDuringAMoveStay() throws IOException {
        File one = write("a/one.txt", "one");
        write("a/two.txt", "two");
        File dest = dir("dest");
        List<String> copied = new ArrayList<>();
        FileOps meddled = new OtherDrive() {
            @Override
            protected void copyVerified(File source, File target, Progress p)
                    throws IOException {
                super.copyVerified(source, target, p);
                copied.add(source.getName());
                if (copied.size() == 2) {
                    write("a/one.txt", "one, edited");
                    write("a/late.txt", "late");
                }
            }
        };
        FileOps.Result r = meddled.transfer(List.of(new File(root, "a")), dest, true, unexpected,
                Progress.NONE);
        assertFalse(r.errors.isEmpty());
        assertEquals("one, edited", read(one));
        assertEquals("late", read(new File(root, "a/late.txt")));
        assertFalse(new File(root, "a/two.txt").exists());
    }

    @Test
    public void cancelLeavesNoHalfCopy() throws IOException {
        write("a/one.txt", "one");
        File dest = dir("dest");
        Progress stop = new Progress() {
            boolean stop;

            @Override
            public void step(String name) {
                stop = true;
            }

            @Override
            public boolean cancelled() {
                return stop;
            }
        };
        FileOps.Result r = new OtherDrive().transfer(List.of(new File(root, "a")), dest, true,
                unexpected, stop);
        assertTrue(r.cancelled);
        assertEquals(0, dest.list().length);
        assertEquals("one", read(new File(root, "a/one.txt")));
    }

    @Test
    public void linksAreNotCopied() throws IOException {
        write("a/one.txt", "one");
        Files.createSymbolicLink(new File(root, "a/link").toPath(), tmp.getRoot().toPath());
        File dest = dir("dest");
        FileOps.Result r = new OtherDrive().transfer(List.of(new File(root, "a")), dest, true,
                unexpected, Progress.NONE);
        assertEquals(1, r.errors.size());
        assertEquals("one", read(new File(root, "a/one.txt")));
        assertEquals(0, dest.list().length);
    }

    @Test
    public void renameNeverOverwrites() throws IOException {
        File a = write("a.txt", "a");
        write("b.txt", "b");
        for (String bad : new String[] {"b.txt", "", "..", "x/y", Trash.DIR_NAME}) {
            try {
                ops.rename(a, bad);
                throw new AssertionError(bad);
            } catch (IOException expected) {
                assertEquals("a", read(a));
            }
        }
        assertEquals("b", read(new File(root, "b.txt")));
        assertEquals("a", read(ops.rename(a, "c.txt")));
    }

    @Test
    public void aFailedCaseRenamePutsTheFileBack() throws IOException {
        File a = write("a", "mine");
        // Stands in for storage that ignores case: "A" is there and is the same file.
        Files.createLink(new File(root, "A").toPath(), a.toPath());
        FileOps failing = new FileOps(file -> trash) {
            @Override
            protected void place(File spare, File target) throws IOException {
                throw new IOException("drive gone");
            }
        };
        try {
            failing.rename(a, "A");
            throw new AssertionError("expected to fail here");
        } catch (IOException expected) {
            assertEquals("mine", read(a));
            assertEquals(2, root.list().length);
        }
    }
}
