// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

/** Small path and file helpers shared by the file logic. */
public final class Paths2 {
    /** Prefix of half-written files and folders. */
    public static final String PART_PREFIX = ".doit-part-";

    private Paths2() {}

    /** True if the path exists, including a link that points nowhere. */
    public static boolean exists(File f) {
        return Files.exists(f.toPath(), LinkOption.NOFOLLOW_LINKS);
    }

    public static boolean isLink(File f) {
        return Files.isSymbolicLink(f.toPath());
    }

    /**
     * True if {@code child} is {@code parent} or anywhere below it, after links are resolved. On
     * storage that ignores case, "Photos" and "photos" are the same folder here too.
     */
    public static boolean isInside(File parent, File child) throws IOException {
        File p = parent.getCanonicalFile();
        File c = child.getCanonicalFile();
        if (within(p.toPath(), c.toPath(), ignoresCase(p))) return true;
        // Also ask the file system, which knows its own rules for names.
        if (!p.exists()) return false;
        for (File f = c; f != null; f = f.getParentFile()) {
            if (f.exists() && Files.isSameFile(p.toPath(), f.toPath())) return true;
        }
        return false;
    }

    static boolean within(Path parent, Path child, boolean ignoreCase) {
        if (!ignoreCase) return child.startsWith(parent);
        if (child.getNameCount() < parent.getNameCount()) return false;
        for (int i = 0; i < parent.getNameCount(); i++) {
            if (!parent.getName(i).toString().equalsIgnoreCase(child.getName(i).toString())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Tried on the deepest name that has letters: does it answer to the other case without a
     * second entry by that name being there?
     */
    static boolean ignoresCase(File dir) {
        for (File f = dir; f != null && f.getParentFile() != null; f = f.getParentFile()) {
            String name = f.getName();
            String other = name.toUpperCase(Locale.ROOT);
            if (other.equals(name)) other = name.toLowerCase(Locale.ROOT);
            if (other.equals(name) || !f.exists()) continue;
            if (!new File(f.getParentFile(), other).exists()) return false;
            String[] listed = f.getParentFile().list();
            return listed != null && !Arrays.asList(listed).contains(other);
        }
        return false;
    }

    /** A name in {@code dir} that nothing uses yet: "a.txt", "a (1).txt", "a (2).txt". */
    public static File unique(File dir, String name, boolean isDirectory) {
        File f = new File(dir, name);
        if (!exists(f)) return f;
        int dot = isDirectory ? -1 : name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 1; ; i++) {
            f = new File(dir, stem + " (" + i + ")" + ext);
            if (!exists(f)) return f;
        }
    }

    public static File partFile(File dir) {
        return new File(dir, PART_PREFIX + UUID.randomUUID());
    }

    /** Refuses names that are empty, are "." or "..", or contain a path separator. */
    public static void checkName(String name) throws IOException {
        if (name == null || name.trim().isEmpty() || name.equals(".") || name.equals("..")
                || name.indexOf('/') >= 0 || name.indexOf('\0') >= 0) {
            throw new IOException("That name is not allowed");
        }
        if (name.equalsIgnoreCase(Trash.DIR_NAME)) {
            throw new IOException("That name is used by the Trash");
        }
    }

    public static void checkCancelled(Progress progress) throws IOException {
        if (progress.cancelled()) throw new InterruptedIOException("Cancelled");
    }

    /** Deletes a file or a whole folder. Links are removed, never followed. */
    public static void deleteTree(File root, Progress progress) throws IOException {
        Files.walkFileTree(root.toPath(), new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs)
                    throws IOException {
                checkCancelled(progress);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
                    throws IOException {
                checkCancelled(progress);
                progress.step(String.valueOf(file.getFileName()));
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException e) throws IOException {
                if (e != null) throw e;
                checkCancelled(progress);
                progress.step(String.valueOf(dir.getFileName()));
                checkCancelled(progress);
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
