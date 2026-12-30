// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Zip and unzip. Neither ever writes over something that is already there. */
public final class Zips {
    static final int MAX_ENTRIES = 100_000;
    /** Folders and empty files take no space to speak of, so free space does not limit them. */
    static final int MAX_BARE = 10_000;
    static final int MAX_DEPTH = 64;
    /** Unzipping stops rather than leave less than this free. */
    static final long KEEP_FREE = 32L << 20;

    private Zips() {}

    public static File zip(List<File> sources, File destDir, String name, Progress progress)
            throws IOException {
        Paths2.checkName(name);
        for (File source : sources) {
            if (Paths2.isLink(source)) throw new IOException("Links are not zipped");
            if (source.isDirectory() && Paths2.isInside(source, destDir)) {
                throw new IOException("The zip cannot be inside a folder being zipped");
            }
        }
        File part = Paths2.partFile(destDir);
        boolean done = false;
        try {
            Set<String> names = new HashSet<>();
            try (ZipOutputStream zip = new ZipOutputStream(
                    Files.newOutputStream(part.toPath(), StandardOpenOption.CREATE_NEW))) {
                for (File source : sources) add(zip, names, source, progress);
            }
            File target = Paths2.unique(destDir, name, false);
            Files.move(part.toPath(), target.toPath());
            done = true;
            return target;
        } finally {
            if (!done) part.delete();
        }
    }

    private static void add(ZipOutputStream zip, Set<String> names, File source, Progress progress)
            throws IOException {
        Path base = source.getAbsoluteFile().getParentFile().toPath();
        Files.walkFileTree(source.getAbsoluteFile().toPath(), new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs)
                    throws IOException {
                put(new ZipEntry(base.relativize(dir).toString() + "/"), dir);
                zip.closeEntry();
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
                    throws IOException {
                if (!attrs.isRegularFile()) {
                    throw new IOException(file.getFileName() + " is a link or special file");
                }
                progress.step(String.valueOf(file.getFileName()));
                put(new ZipEntry(base.relativize(file).toString()), file);
                try (InputStream in = Files.newInputStream(file)) {
                    byte[] buffer = new byte[1 << 16];
                    for (int n; (n = in.read(buffer)) >= 0; ) {
                        Paths2.checkCancelled(progress);
                        zip.write(buffer, 0, n);
                    }
                }
                zip.closeEntry();
                return FileVisitResult.CONTINUE;
            }

            private void put(ZipEntry entry, Path path) throws IOException {
                Paths2.checkCancelled(progress);
                if (!names.add(entry.getName())) {
                    throw new IOException("Two items would share the name " + entry.getName());
                }
                entry.setTime(path.toFile().lastModified());
                zip.putNextEntry(entry);
            }
        });
    }

    /** The path an entry may be written to, inside {@code dir}. Anything odd is refused. */
    static File safeTarget(File dir, String name) throws IOException {
        String path = name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
        if (path.isEmpty() || path.indexOf('\\') >= 0 || path.indexOf('\0') >= 0) {
            throw new IOException("Unsafe name in zip: " + name);
        }
        for (String segment : path.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")
                    || segment.equalsIgnoreCase(Trash.DIR_NAME)) {
                throw new IOException("Unsafe name in zip: " + name);
            }
        }
        File target = new File(dir, path);
        if (!target.getCanonicalPath().startsWith(dir.getCanonicalPath() + File.separator)) {
            throw new IOException("Unsafe name in zip: " + name);
        }
        return target;
    }

    /**
     * Unzips into a new folder named after the zip. One bad entry rejects the whole archive, and
     * a failed or cancelled run leaves nothing behind.
     */
    public static File unzip(File archive, File destDir, Progress progress) throws IOException {
        return unzip(archive, destDir, progress, MAX_ENTRIES, MAX_BARE);
    }

    /** Counts what the zip would make, before anything is made. */
    private static void checkSize(ZipFile zip, int maxEntries, int maxBare, Progress progress)
            throws IOException {
        if (zip.size() > maxEntries) throw new IOException("Too many items in this zip");
        Set<String> folders = new HashSet<>();
        int empty = 0;
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            Paths2.checkCancelled(progress);
            ZipEntry entry = entries.nextElement();
            String path = entry.getName();
            int depth = 0;
            // Each "/" ends a folder, whether or not the zip lists it.
            for (int i = path.indexOf('/'); i >= 0; i = path.indexOf('/', i + 1)) {
                if (++depth > MAX_DEPTH) throw new IOException("Folders too deep in this zip");
                folders.add(path.substring(0, i));
                if (folders.size() > maxBare) break;
            }
            if (!entry.isDirectory() && entry.getSize() == 0) empty++;
            if (folders.size() + empty > maxBare) {
                throw new IOException("Too many folders or empty files in this zip");
            }
        }
    }

    static File unzip(File archive, File destDir, Progress progress, int maxEntries, int maxBare)
            throws IOException {
        String name = archive.getName();
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);
        if (name.equals(".") || name.equals("..") || name.equalsIgnoreCase(Trash.DIR_NAME)) {
            name = "Unzipped";
        }
        File part = Paths2.partFile(destDir);
        boolean done = false;
        try (ZipFile zip = new ZipFile(archive)) {
            checkSize(zip, maxEntries, maxBare, progress);
            Files.createDirectory(part.toPath());
            Enumeration<? extends ZipEntry> entries = zip.entries();
            byte[] buffer = new byte[1 << 16];
            while (entries.hasMoreElements()) {
                Paths2.checkCancelled(progress);
                ZipEntry entry = entries.nextElement();
                File target = safeTarget(part, entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(target.toPath());
                    continue;
                }
                progress.step(target.getName());
                Files.createDirectories(target.getParentFile().toPath());
                // CREATE_NEW: a zip that names one file twice fails instead of overwriting.
                try (InputStream in = zip.getInputStream(entry);
                        OutputStream out = Files.newOutputStream(target.toPath(),
                                StandardOpenOption.CREATE_NEW)) {
                    for (int n; (n = in.read(buffer)) >= 0; ) {
                        Paths2.checkCancelled(progress);
                        if (destDir.getUsableSpace() < KEEP_FREE + n) {
                            throw new IOException("Not enough free space");
                        }
                        out.write(buffer, 0, n);
                    }
                }
                if (entry.getTime() > 0) target.setLastModified(entry.getTime());
            }
            File folder = Paths2.unique(destDir, name, true);
            Files.move(part.toPath(), folder.toPath());
            done = true;
            return folder;
        } finally {
            if (!done && Paths2.exists(part)) Paths2.deleteTree(part, Progress.NONE);
        }
    }
}
