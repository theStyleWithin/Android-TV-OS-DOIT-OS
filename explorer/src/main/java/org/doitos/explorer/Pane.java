// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import org.doitos.explorer.core.History;
import org.doitos.explorer.core.Listing;
import org.doitos.explorer.core.Trash;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** What one side of a tab is showing. */
final class Pane {
    /** A folder, a search below a folder, or the Trash. */
    record Loc(File dir, String query, boolean trash) {
        static Loc folder(File dir) {
            return new Loc(dir, null, false);
        }

        static Loc inTrash() {
            return new Loc(null, null, true);
        }

        String title() {
            if (trash) return "Trash";
            if (query != null) return "Search: " + query;
            return Objects.requireNonNull(dir).getName();
        }
    }

    final History<Loc> history;
    final Set<File> selected = new LinkedHashSet<>();
    final List<Listing.Item> items = new ArrayList<>();
    final Map<File, Trash.Entry> trashed = new HashMap<>();
    /** The row the controller or keyboard is on. */
    File focused;
    /** While true, a press adds to the selection instead of opening. */
    boolean selecting;
    int anchor = -1;
    String message = "";
    volatile int generation;
    /** True from the start of a load until its rows arrive. Nothing can be acted on then. */
    boolean loading;
    /**
     * Give the files the controller focus once rows arrive: at first, and again if they had it
     * when a load began. An empty list cannot take focus, so it has to wait for the rows.
     */
    boolean refocus = true;

    Pane(File start) {
        history = new History<>(Loc.folder(start));
    }

    static String count(int items) {
        return items == 1 ? "1 item" : items + " items";
    }

    Loc loc() {
        return history.current();
    }

    void clearSelection() {
        selected.clear();
        selecting = false;
        anchor = -1;
    }

    /** Drops the old rows at once, so that they cannot be acted on under a new folder. */
    void beginLoad() {
        loading = true;
        items.clear();
        trashed.clear();
        message = "Loading…";
    }

    /** Shows the new rows, keeping only those parts of the selection that are still there. */
    void finishLoad(List<Listing.Item> found, List<Trash.Entry> entries, String text) {
        loading = false;
        items.clear();
        items.addAll(found);
        trashed.clear();
        for (Trash.Entry e : entries) trashed.put(e.file, e);
        message = text;
        Set<File> present = new HashSet<>();
        for (Listing.Item i : found) present.add(i.file);
        selected.retainAll(present);
        if (focused != null && !present.contains(focused)) focused = null;
        if (selected.isEmpty()) selecting = false;
    }

    /** What an action applies to: the selection, or else the focused row. */
    List<File> targets() {
        if (loading) return new ArrayList<>();
        if (!selected.isEmpty()) return new ArrayList<>(selected);
        List<File> one = new ArrayList<>();
        if (focused != null) one.add(focused);
        return one;
    }
}
