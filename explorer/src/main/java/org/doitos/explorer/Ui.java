// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** DO IT Dark colours and the few widgets the app is built from. */
final class Ui {
    static final int INK = 0xff0b0e16;
    static final int NAVY = 0xff161c33;
    static final int PANEL = 0xff222a46;
    static final int GLASS = 0xcc222a46;
    static final int MINT = 0xff7ee0c3;
    static final int SKY = 0xff74c0fc;
    static final int LAVENDER = 0xffb197fc;
    static final int WARNING = 0xffffb86b;
    static final int TEXT = 0xfff4f6fb;
    static final int DIM = 0xff9aa3b8;

    private Ui() {}

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable box(Context c, int fill, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, 8));
        if (stroke != 0) d.setStroke(dp(c, 2), stroke);
        return d;
    }

    /** A background that shows where the controller or keyboard focus is. */
    static StateListDrawable focusable(Context c, int fill) {
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[] {android.R.attr.state_focused}, box(c, fill, MINT));
        d.addState(new int[] {android.R.attr.state_pressed}, box(c, PANEL, SKY));
        d.addState(new int[] {android.R.attr.state_hovered}, box(c, PANEL, 0));
        d.addState(new int[0], box(c, fill, 0));
        return d;
    }

    static TextView text(Context c, CharSequence s, int sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static TextView line(Context c, CharSequence s, int sp, int color) {
        TextView t = text(c, s, sp, color);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        return t;
    }

    static Button button(Context c, CharSequence label, View.OnClickListener click) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(TEXT);
        b.setSingleLine(true);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(c, 10), dp(c, 7), dp(c, 10), dp(c, 7));
        b.setStateListAnimator(null);
        b.setBackground(focusable(c, NAVY));
        b.setOnClickListener(click);
        return b;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(android.view.Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
}
