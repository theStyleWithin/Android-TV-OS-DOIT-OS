// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

/**
 * A restorable Trash, one per volume, in {@code <volume>/.doit-trash}. Items are renamed into it,
 * so nothing is copied. Each has its own folder and a small record of where it came from. The
 * record is read from a drive that anyone may have edited, so its path is checked before use.
 */
public final class Trash {
    public static final String DIR_NAME = ".doit-trash";

    public interface Locator {
        /** The Trash for the volume that holds {@code file}, or null. */
        Trash trashFor(File file) throws IOException;
    }

    public static final class Entry {
        public final File file;
        /** Where it was, or null if the record is missing or not usable. */
        public final File original;
        public final long deletedAt;
        public final Trash trash;
        private final File folder;
        private final File record;

        private Entry(Trash trash, File file, File original, long deletedAt, File folder,
                File record) {
            this.trash = trash;
            this.file = file;
            this.original = original;
            this.deletedAt = deletedAt;
            this.folder = folder;
            this.record = record;
        }
    }

    private final File root;
    private final File dir;

    public Trash(File volumeRoot) {
        root = volumeRoot.getAbsoluteFile();
        dir = new File(root, DIR_NAME);
    }

    public Entry put(File file) throws IOException {
        File f = file.getAbsoluteFile();
        if (!Paths2.exists(f)) throw new IOException("It is no longer there");
        File parent = f.getParentFile();
        // The parent is resolved, not the item, so that a link is trashed as a link.
        if (parent == null || !Paths2.isInside(root, parent)) {
            throw new IOException("It is not on this volume");
        }
        File real = new File(parent.getCanonicalFile(), f.getName());
        File realRoot = root.getCanonicalFile();
        File realTrash = new File(realRoot, DIR_NAME);
        if (real.equals(realRoot) || real.toPath().startsWith(realTrash.toPath())
                || realTrash.toPath().startsWith(real.toPath())) {
            throw new IOException("That cannot go to the Trash");
        }
        prepare();
        long now = System.currentTimeMillis();
        String id = now + "-" + UUID.randomUUID().toString().substring(0, 8);
        File folder = new File(new File(dir, "files"), id);
        File record = new File(new File(dir, "info"), id + ".properties");
        Files.createDirectory(folder.toPath());
        Properties p = new Properties();
        String relative = realRoot.toPath().relativize(real.toPath()).toString();
        p.setProperty("path", relative);
        p.setProperty("deleted", Long.toString(now));
        boolean moved = false;
        try {
            try (OutputStream out = Files.newOutputStream(record.toPath())) {
                p.store(out, "Doit explorer Trash");
            }
            File kept = new File(folder, f.getName());
            Files.move(f.toPath(), kept.toPath(), StandardCopyOption.ATOMIC_MOVE);
            moved = true;
            return new Entry(this, kept, new File(root, relative), now, folder, record);
        } finally {
            if (!moved) {
                record.delete();
                folder.delete();
            }
        }
    }

    public List<Entry> list() {
        List<Entry> entries = new ArrayList<>();
        if (hasLink()) return entries;
        File[] folders = new File(dir, "files").listFiles();
        if (folders == null) return entries;
        for (File folder : folders) {
            if (Paths2.isLink(folder)) continue;
            File[] held = folder.listFiles();
            if (held == null || held.length != 1) continue;
            File record = new File(new File(dir, "info"), folder.getName() + ".properties");
            File original = null;
            long when = folder.lastModified();
            try (InputStream in = Files.newInputStream(record.toPath())) {
                Properties p = new Properties();
                p.load(in);
                original = safeOriginal(p.getProperty("path"));
                when = Long.parseLong(p.getProperty("deleted", Long.toString(when)));
            } catch (IOException | IllegalArgumentException ignored) {
                // Still listed: the item must not become invisible because its record is bad.
            }
            entries.add(new Entry(this, held[0], original, when, folder, record));
        }
        entries.sort((a, b) -> Long.compare(b.deletedAt, a.deletedAt));
        return entries;
    }

    private File safeOriginal(String relative) throws IOException {
        if (relative == null || relative.isEmpty()) return null;
        for (String part : relative.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")
                    || part.equalsIgnoreCase(DIR_NAME)) {
                return null;
            }
        }
        File f = new File(root, relative);
        return Paths2.isInside(root, f.getParentFile()) ? f : null;
    }

    /**
     * Puts an item back. If its old name is taken it gets a numbered one; nothing is overwritten.
     * An item with no usable record goes to a "Restored" folder on the same volume.
     */
    public File restore(Entry entry) throws IOException {
        refuseLinks();
        File target = entry.original != null ? entry.original
                : new File(new File(root, "Restored"), entry.file.getName());
        File parent = target.getParentFile();
        if (!Paths2.isInside(root, parent)) throw new IOException("The old folder is not safe");
        Files.createDirectories(parent.toPath());
        File free = Paths2.unique(parent, target.getName(), entry.file.isDirectory());
        Files.move(entry.file.toPath(), free.toPath(), StandardCopyOption.ATOMIC_MOVE);
        entry.record.delete();
        entry.folder.delete();
        return free;
    }

    public void deleteForever(Entry entry, Progress progress) throws IOException {
        // The drive may have changed since the list was read.
        refuseLinks();
        Paths2.deleteTree(entry.folder, progress);
        entry.record.delete();
    }

    /** A link in place of any of these would lead reads and deletes somewhere else. */
    private boolean hasLink() {
        return Paths2.isLink(dir) || Paths2.isLink(new File(dir, "files"))
                || Paths2.isLink(new File(dir, "info"));
    }

    private void refuseLinks() throws IOException {
        if (hasLink()) throw new IOException("The Trash folder is a link, not using it");
    }

    private void prepare() throws IOException {
        refuseLinks();
        Files.createDirectories(new File(dir, "files").toPath());
        Files.createDirectories(new File(dir, "info").toPath());
        // Keeps trashed pictures and music out of media libraries.
        new File(dir, ".nomedia").createNewFile();
    }
}
