// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.doitos.explorer.core.Listing;
import org.junit.Test;

import java.io.File;
import java.util.List;

public class PaneTest {
    @Test
    public void nothingCanBeActedOnWhileLoading() {
        Pane pane = new Pane(new File("/a"));
        File file = new File("/a/f");
        pane.finishLoad(List.of(new Listing.Item(file)), List.of(), "");
        pane.selected.add(file);
        pane.focused = file;
        assertEquals(List.of(file), pane.targets());

        pane.beginLoad();
        assertTrue(pane.items.isEmpty());
        assertTrue(pane.trashed.isEmpty());
        assertTrue(pane.targets().isEmpty());

        pane.finishLoad(List.of(new Listing.Item(new File("/b/g"))), List.of(), "");
        assertTrue(pane.targets().isEmpty());
        assertNull(pane.focused);
    }

    @Test
    public void aNewPaneWantsTheControllerFocusAndCountsInWords() {
        assertTrue(new Pane(new File("/a")).refocus);
        assertEquals("1 item", Pane.count(1));
        assertEquals("0 items", Pane.count(0));
    }
}
