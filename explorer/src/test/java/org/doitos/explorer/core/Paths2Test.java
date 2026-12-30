// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.file.Paths;

public class Paths2Test {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void insideIgnoresCaseOnlyWhereTheStorageDoes() throws IOException {
        assertTrue(Paths2.within(Paths.get("/r/Photos"), Paths.get("/r/photos/x"), true));
        assertFalse(Paths2.within(Paths.get("/r/Photos"), Paths.get("/r/photos/x"), false));
        assertFalse(Paths2.within(Paths.get("/r/Photos"), Paths.get("/r/photos2"), true));
        // The computer running the tests keeps case apart, so these are two folders.
        File upper = tmp.newFolder("Photos");
        File lower = tmp.newFolder("photos");
        assertFalse(Paths2.ignoresCase(upper));
        assertFalse(Paths2.isInside(upper, lower));
        assertTrue(Paths2.isInside(upper, new File(upper, "new")));
    }

    @Test
    public void cancelledDeleteKeepsEmptyFolders() throws IOException {
        File top = tmp.newFolder("top");
        new File(top, "a/b").mkdirs();
        Progress stopped = new Progress() {
            @Override
            public boolean cancelled() {
                return true;
            }
        };
        assertThrows(InterruptedIOException.class, () -> Paths2.deleteTree(top, stopped));
        assertTrue(new File(top, "a/b").isDirectory());
    }

    @Test
    public void cancelDuringADeleteStopsBeforeTheNextFolder() throws IOException {
        File top = tmp.newFolder("top");
        new File(top, "a/b").mkdirs();
        Progress afterFirst = new Progress() {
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
        assertThrows(InterruptedIOException.class, () -> Paths2.deleteTree(top, afterFirst));
        assertTrue(top.isDirectory());
    }
}
