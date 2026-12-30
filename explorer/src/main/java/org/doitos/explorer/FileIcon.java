// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import org.doitos.explorer.core.Listing;

import java.util.Locale;

/** A folder shape, or a coloured tile with the file's extension. No image files to ship. */
final class FileIcon extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean folder;
    private final String label;
    private final int color;

    FileIcon(String name, boolean directory) {
        folder = directory;
        String ext = Listing.extensionOf(name);
        label = ext.length() > 4 ? ext.substring(0, 4).toUpperCase(Locale.ROOT)
                : ext.toUpperCase(Locale.ROOT);
        color = directory ? Ui.SKY : colorFor(ext);
    }

    private static int colorFor(String ext) {
        switch (ext) {
            case "mp4": case "mkv": case "webm": case "avi": case "mov":
                return Ui.WARNING;
            case "mp3": case "flac": case "ogg": case "wav": case "m4a": case "opus":
                return Ui.LAVENDER;
            case "apk": case "apks": case "apkm": case "xapk": case "zip":
                return Ui.MINT;
            case "png": case "jpg": case "jpeg": case "gif": case "webp":
                return Ui.SKY;
            default:
                return 0xffc7cce0;
        }
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        float w = b.width();
        float h = b.height();
        paint.setColor(color);
        if (folder) {
            paint.setAlpha(190);
            canvas.drawRoundRect(b.left + w * .08f, b.top + h * .14f, b.left + w * .52f,
                    b.top + h * .40f, w * .06f, w * .06f, paint);
            paint.setAlpha(255);
            canvas.drawRoundRect(b.left + w * .08f, b.top + h * .26f, b.left + w * .92f,
                    b.top + h * .86f, w * .07f, w * .07f, paint);
            return;
        }
        canvas.drawRoundRect(b.left + w * .18f, b.top + h * .10f, b.left + w * .82f,
                b.top + h * .90f, w * .08f, w * .08f, paint);
        paint.setColor(Ui.INK);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(h * .18f);
        canvas.drawText(label, b.exactCenterX(), b.top + h * .76f, paint);
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
