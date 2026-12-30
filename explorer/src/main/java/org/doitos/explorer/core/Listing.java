// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/** Reading folders: sort, hidden files and search of local files. */
public final class Listing {
    public enum SortKey { NAME, SIZE, TYPE, MODIFIED }

    /** One row, with the slow file questions already answered off the screen thread. */
    public static final class Item {
        public final File file;
        public final String name;
        public final boolean directory;
        public final long size;
        public final long modified;

        public Item(File file) {
            this.file = file;
            name = file.getName();
            directory = file.isDirectory();
            size = directory ? 0 : file.length();
            modified = file.lastModified();
        }

        public String extension() {
            return extensionOf(name);
        }
    }

    private Listing() {}

    public static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
    }

    /** Returns null if the folder cannot be read, which is not the same as empty. */
    public static List<Item> list(File dir, boolean showHidden, SortKey key, boolean descending) {
        File[] files = dir.listFiles();
        if (files == null) return null;
        List<Item> items = new ArrayList<>(files.length);
        for (File f : files) {
            if (skip(f.getName(), showHidden)) continue;
            items.add(new Item(f));
        }
        sort(items, key, descending);
        return items;
    }

    private static boolean skip(String name, boolean showHidden) {
        return name.equalsIgnoreCase(Trash.DIR_NAME) || (!showHidden && name.startsWith("."));
    }

    /** Folders stay first whichever way the rest is sorted, as Dolphin does by default. */
    public static void sort(List<Item> items, SortKey key, boolean descending) {
        Comparator<Item> byName = (a, b) -> naturalCompare(a.name, b.name);
        Comparator<Item> order;
        switch (key) {
            case SIZE:
                order = Comparator.<Item>comparingLong(i -> i.size).thenComparing(byName);
                break;
            case TYPE:
                order = Comparator.<Item, String>comparing(Item::extension).thenComparing(byName);
                break;
            case MODIFIED:
                order = Comparator.<Item>comparingLong(i -> i.modified).thenComparing(byName);
                break;
            default:
                order = byName;
        }
        if (descending) order = order.reversed();
        Comparator<Item> foldersFirst = Comparator.comparingInt(i -> i.directory ? 0 : 1);
        items.sort(foldersFirst.thenComparing(order));
    }

    /** Ignores case and compares runs of digits as numbers, so "2" comes before "10". */
    public static int naturalCompare(String a, String b) {
        int i = 0;
        int j = 0;
        while (i < a.length() && j < b.length()) {
            char x = a.charAt(i);
            char y = b.charAt(j);
            if (digit(x) && digit(y)) {
                int si = i;
                int sj = j;
                while (i < a.length() && digit(a.charAt(i))) i++;
                while (j < b.length() && digit(b.charAt(j))) j++;
                String n = a.substring(si, i).replaceFirst("^0+", "");
                String m = b.substring(sj, j).replaceFirst("^0+", "");
                int c = n.length() != m.length() ? n.length() - m.length() : n.compareTo(m);
                if (c != 0) return c;
            } else {
                int c = Character.compare(Character.toLowerCase(x), Character.toLowerCase(y));
                if (c != 0) return c;
                i++;
                j++;
            }
        }
        int rest = (a.length() - i) - (b.length() - j);
        return rest != 0 ? rest : a.compareTo(b);
    }

    private static boolean digit(char c) {
        return c >= '0' && c <= '9';
    }

    /** Names containing the text, anywhere below {@code root}. Links are not followed. */
    public static List<Item> search(File root, String text, boolean showHidden, int limit,
            Progress progress) {
        String wanted = text.toLowerCase(Locale.ROOT);
        List<Item> found = new ArrayList<>();
        Deque<File> todo = new ArrayDeque<>();
        todo.add(root);
        while (!todo.isEmpty() && found.size() < limit && !progress.cancelled()) {
            File[] files = todo.removeFirst().listFiles();
            if (files == null) continue;
            for (File f : files) {
                if (skip(f.getName(), showHidden)) continue;
                if (found.size() < limit
                        && f.getName().toLowerCase(Locale.ROOT).contains(wanted)) {
                    found.add(new Item(f));
                }
                if (f.isDirectory() && !Paths2.isLink(f)) todo.add(f);
            }
        }
        return found;
    }
}
