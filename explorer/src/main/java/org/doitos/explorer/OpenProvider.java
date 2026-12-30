// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import org.doitos.explorer.core.InstallGate;
import org.doitos.explorer.core.Listing;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Read-only access to a file the person chose to open in another app. Not exported: an app can
 * only read the addresses it has been granted. App packages are never served.
 */
public final class OpenProvider extends ContentProvider {
    private static final String AUTHORITY = "org.doitos.explorer.open";
    private static final String PACKAGE_TYPE = "application/vnd.android.package-archive";

    static Uri uriFor(File file) {
        return new Uri.Builder().scheme("content").authority(AUTHORITY)
                .appendPath(file.getAbsolutePath()).build();
    }

    static String typeOf(String name) {
        String type = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(Listing.extensionOf(name));
        if (type == null || type.equals(PACKAGE_TYPE)) return "application/octet-stream";
        return type;
    }

    private File fileFor(Uri uri) throws FileNotFoundException {
        String path = uri.getLastPathSegment();
        if (path == null) throw new FileNotFoundException();
        File file = new File(path);
        if (new Volumes(getContext()).volumeOf(file) == null || !file.isFile()
                || InstallGate.isPackage(file)) {
            throw new FileNotFoundException("Not available");
        }
        return file;
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException("Read only");
        return ParcelFileDescriptor.open(fileFor(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] args,
            String sort) {
        File file;
        try {
            file = fileFor(uri);
        } catch (FileNotFoundException e) {
            return null;
        }
        String[] columns = projection != null ? projection
                : new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cursor = new MatrixCursor(columns);
        Object[] row = new Object[columns.length];
        for (int i = 0; i < columns.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(columns[i])) row[i] = file.getName();
            if (OpenableColumns.SIZE.equals(columns[i])) row[i] = file.length();
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        String path = uri.getLastPathSegment();
        return path == null ? null : typeOf(path);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int delete(Uri uri, String selection, String[] args) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] args) {
        throw new UnsupportedOperationException();
    }
}
