// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Copy, move, rename and new folder.
 *
 * <p>Rules: nothing is overwritten without an answer from {@link Conflicts}, and "replace" sends
 * the old item to the Trash. A copy is built under a temporary name, read back and compared, and
 * only then given its real name. A move that has to copy deletes only the files it copied and
 * checked, and only if their size and date have not changed since.
 */
public class FileOps {
    public enum Choice { SKIP, KEEP_BOTH, REPLACE, CANCEL }

    public interface Conflicts {
        Choice ask(File source, File existing);
    }

    public static final class Result {
        public int done;
        public int skipped;
        public boolean cancelled;
        public final List<String> errors = new ArrayList<>();
    }

    private final Trash.Locator trashes;

    public FileOps(Trash.Locator trashes) {
        this.trashes = trashes;
    }

    public Result transfer(List<File> sources, File destDir, boolean move, Conflicts conflicts,
            Progress progress) {
        Result result = new Result();
        for (File source : sources) {
            if (progress.cancelled()) {
                result.cancelled = true;
                break;
            }
            try {
                if (!one(source, destDir, move, conflicts, progress, result)) {
                    result.cancelled = true;
                    break;
                }
            } catch (InterruptedIOException e) {
                result.cancelled = true;
                break;
            } catch (IOException | RuntimeException e) {
                result.errors.add(source.getName() + ": " + describe(e));
            }
        }
        return result;
    }

    /** Returns false if the person chose to stop. */
    private boolean one(File source, File destDir, boolean move, Conflicts conflicts,
            Progress progress, Result result) throws IOException {
        if (!Paths2.exists(source)) throw new IOException("it is no longer there");
        if (Paths2.isLink(source)) throw new IOException("links are not copied or moved");
        if (!destDir.isDirectory()) throw new IOException("the destination is not a folder");
        boolean isDir = source.isDirectory();
        if (isDir && Paths2.isInside(source, destDir)) {
            throw new IOException("a folder cannot go inside itself");
        }
        File target = new File(destDir, source.getName());
        boolean replace = false;
        if (Paths2.exists(target)) {
            boolean same = Files.isSameFile(source.toPath(), target.toPath());
            if (same && move) {
                result.skipped++;
                return true;
            }
            Choice choice = conflicts.ask(source, target);
            if (choice == Choice.CANCEL) return false;
            if (choice == Choice.SKIP || (same && choice == Choice.REPLACE)) {
                result.skipped++;
                return true;
            }
            if (choice == Choice.REPLACE) {
                if (Paths2.isInside(target, source)) {
                    throw new IOException("cannot replace a folder that holds the source");
                }
                replace = true;
            } else {
                target = Paths2.unique(destDir, source.getName(), isDir);
            }
        }

        if (move && !replace && tryRename(source, target)) {
            result.done++;
            return true;
        }

        List<Copied> manifest = new ArrayList<>();
        File part = Paths2.partFile(destDir);
        boolean placed = false;
        try {
            // Replacing on the same volume goes through the copy too, so that the old item
            // stays in place until the new one is complete.
            copyTree(source, part, manifest, progress);
            Paths2.checkCancelled(progress);
            Trash.Entry old = replace ? trashOld(target) : null;
            try {
                if (Paths2.exists(target)) {
                    target = Paths2.unique(destDir, source.getName(), isDir);
                }
                Files.move(part.toPath(), target.toPath());
                placed = true;
            } finally {
                if (!placed && old != null) old.trash.restore(old);
            }
        } finally {
            if (!placed && Paths2.exists(part)) Paths2.deleteTree(part, Progress.NONE);
        }
        if (move) removeCopied(source, manifest, result);
        result.done++;
        return true;
    }

    private Trash.Entry trashOld(File target) throws IOException {
        Trash trash = trashes == null ? null : trashes.trashFor(target);
        if (trash == null) throw new IOException("no Trash here, so nothing was replaced");
        return trash.put(target);
    }

    /** Same-volume move. Returns false if the two places are on different volumes. */
    protected boolean tryRename(File source, File target) throws IOException {
        if (Paths2.exists(target)) throw new IOException("something with that name appeared");
        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (AtomicMoveNotSupportedException e) {
            return false;
        }
    }

    private static final class Copied {
        final File source;
        final boolean directory;
        final long size;
        final long modified;

        Copied(File source, boolean directory) {
            this.source = source;
            this.directory = directory;
            this.size = directory ? 0 : source.length();
            this.modified = source.lastModified();
        }
    }

    private void copyTree(File source, File dest, List<Copied> manifest, Progress progress)
            throws IOException {
        Path from = source.toPath();
        Path to = dest.toPath();
        Files.walkFileTree(from, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs)
                    throws IOException {
                Paths2.checkCancelled(progress);
                manifest.add(new Copied(dir.toFile(), true));
                Files.createDirectory(to.resolve(from.relativize(dir)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
                    throws IOException {
                if (!attrs.isRegularFile()) {
                    throw new IOException(file.getFileName() + " is a link or special file");
                }
                Copied entry = new Copied(file.toFile(), false);
                progress.step(String.valueOf(file.getFileName()));
                Path out = file.equals(from) ? to : to.resolve(from.relativize(file));
                copyVerified(file.toFile(), out.toFile(), progress);
                manifest.add(entry);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /** Copies one file, forces it out, reads it back and compares checksums. */
    protected void copyVerified(File source, File dest, Progress progress) throws IOException {
        MessageDigest written = sha256();
        long length = 0;
        byte[] buffer = new byte[1 << 17];
        try (InputStream in = Files.newInputStream(source.toPath());
                FileChannel channel = FileChannel.open(dest.toPath(),
                        StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                OutputStream out = Channels.newOutputStream(channel)) {
            for (int n; (n = in.read(buffer)) >= 0; ) {
                Paths2.checkCancelled(progress);
                out.write(buffer, 0, n);
                written.update(buffer, 0, n);
                length += n;
            }
            channel.force(true);
        }
        verify(dest, length, written.digest(), progress);
        // Not every drive can store the date; that is not a failed copy.
        dest.setLastModified(source.lastModified());
    }

    protected void verify(File dest, long length, byte[] digest, Progress progress)
            throws IOException {
        MessageDigest read = sha256();
        byte[] buffer = new byte[1 << 17];
        long total = 0;
        try (InputStream in = Files.newInputStream(dest.toPath())) {
            for (int n; (n = in.read(buffer)) >= 0; ) {
                Paths2.checkCancelled(progress);
                read.update(buffer, 0, n);
                total += n;
            }
        }
        if (total != length || !MessageDigest.isEqual(digest, read.digest())) {
            throw new IOException("the copy does not match the original");
        }
    }

    private void removeCopied(File source, List<Copied> manifest, Result result) {
        for (Copied c : manifest) {
            if (c.directory) continue;
            if (c.source.length() != c.size || c.source.lastModified() != c.modified) {
                result.errors.add(c.source.getName() + ": changed during the move, original kept");
            } else if (!c.source.delete()) {
                result.errors.add(c.source.getName() + ": copied, but the original stayed");
            }
        }
        // Parents were listed first, so go backwards. delete() refuses a folder that is not empty.
        for (int i = manifest.size() - 1; i >= 0; i--) {
            Copied c = manifest.get(i);
            if (c.directory) c.source.delete();
        }
        if (Paths2.exists(source) && source.isDirectory()) {
            result.errors.add(source.getName() + ": some items stayed in the original folder");
        }
    }

    public File rename(File file, String newName) throws IOException {
        Paths2.checkName(newName);
        if (newName.equals(file.getName())) return file;
        File target = new File(file.getParentFile(), newName);
        if (Paths2.exists(target)) {
            // On a drive that ignores case, "a" and "A" are one file: go through a spare name.
            if (!newName.equalsIgnoreCase(file.getName())
                    || !Files.isSameFile(file.toPath(), target.toPath())) {
                throw new IOException("Something is already called " + newName);
            }
            // Not a ".doit-part-" name: this is the only copy, never something to clean up.
            File spare = new File(file.getParentFile(), ".doit-rename-"
                    + UUID.randomUUID().toString().substring(0, 8) + "-" + file.getName());
            Files.move(file.toPath(), spare.toPath());
            boolean renamed = false;
            try {
                place(spare, target);
                renamed = true;
            } finally {
                if (!renamed) Files.move(spare.toPath(), file.toPath());
            }
            return target;
        }
        Files.move(file.toPath(), target.toPath());
        return target;
    }

    /** The second half of a change of capitals. */
    protected void place(File spare, File target) throws IOException {
        Files.move(spare.toPath(), target.toPath());
    }

    public File newFolder(File parent, String name) throws IOException {
        Paths2.checkName(name);
        File folder = new File(parent, name);
        if (Paths2.exists(folder)) throw new IOException("Something is already called " + name);
        Files.createDirectory(folder.toPath());
        return folder;
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String describe(Exception e) {
        String kind = e.getClass().getSimpleName();
        if (kind.equals("AccessDeniedException")) return "access denied";
        if (kind.equals("FileAlreadyExistsException")) return "something with that name exists";
        if (kind.equals("NoSuchFileException")) return "it is no longer there";
        String message = e.getMessage();
        return message == null ? kind : message;
    }
}
