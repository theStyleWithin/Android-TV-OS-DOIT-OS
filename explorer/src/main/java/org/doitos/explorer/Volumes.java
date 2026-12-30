// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import android.content.Context;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;

import org.doitos.explorer.core.Trash;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * The box's storage and any drives Android has mounted for this account. Nothing outside these
 * can be browsed. Keeping accounts apart is Android's job: each has its own primary storage.
 */
final class Volumes implements Trash.Locator {
    static final class Volume {
        final File root;
        final String label;
        final boolean primary;

        Volume(File root, String label, boolean primary) {
            this.root = root;
            this.label = label;
            this.primary = primary;
        }
    }

    private final Context context;
    private volatile List<Volume> list = new ArrayList<>();

    Volumes(Context context) {
        this.context = context;
        refresh();
    }

    void refresh() {
        List<Volume> found = new ArrayList<>();
        StorageManager manager = context.getSystemService(StorageManager.class);
        for (StorageVolume v : manager.getStorageVolumes()) {
            File dir = v.getDirectory();
            String state = v.getState();
            if (dir == null || !(Environment.MEDIA_MOUNTED.equals(state)
                    || Environment.MEDIA_MOUNTED_READ_ONLY.equals(state))) {
                continue;
            }
            String label = v.isPrimary() ? "Box storage" : v.getDescription(context);
            found.add(new Volume(dir, label, v.isPrimary()));
        }
        list = found;
    }

    List<Volume> all() {
        return list;
    }

    File home() {
        for (Volume v : list) {
            if (v.primary) return v.root;
        }
        return Environment.getExternalStorageDirectory();
    }

    /** The volume holding {@code file}, after links and ".." are resolved, or null. */
    Volume volumeOf(File file) {
        try {
            String path = file.getCanonicalPath();
            for (Volume v : list) {
                String root = v.root.getCanonicalPath();
                if (path.equals(root) || path.startsWith(root + File.separator)) return v;
            }
        } catch (IOException ignored) {
            // A path that cannot be resolved is not on any volume.
        }
        return null;
    }

    @Override
    public Trash trashFor(File file) {
        Volume v = volumeOf(file);
        return v == null ? null : new Trash(v.root);
    }
}
