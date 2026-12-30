// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import android.content.Context;
import android.graphics.drawable.StateListDrawable;
import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.doitos.explorer.core.Listing;
import org.doitos.explorer.core.Trash;

import java.util.Locale;

/** Draws a {@link Pane} in the Icons, Compact or Details view. */
final class PaneView extends LinearLayout {
    enum Mode { ICONS, COMPACT, DETAILS }

    interface Host {
        void activate(PaneView view);
        void press(PaneView view, int position);
        void longPress(PaneView view, int position);
        void focusMoved(PaneView view);
        void sortBy(Listing.SortKey key);
    }

    private static final int[] ICON_DP = {32, 44, 60, 80, 104};

    private final Host host;
    private final LinearLayout header;
    private final FrameLayout body;
    private final TextView empty;
    AbsListView list;
    Pane pane;
    private Mode mode = Mode.ICONS;
    private int zoom = 1;

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override
        public int getCount() {
            return pane == null ? 0 : pane.items.size();
        }

        @Override
        public Object getItem(int position) {
            return pane.items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View old, ViewGroup parent) {
            return cell(pane.items.get(position));
        }
    };

    PaneView(Context context, Host host) {
        super(context);
        this.host = host;
        setOrientation(VERTICAL);
        setPadding(Ui.dp(context, 2), Ui.dp(context, 2), Ui.dp(context, 2), Ui.dp(context, 2));
        header = Ui.row(context);
        header.addView(column("Name", Listing.SortKey.NAME), weight(5));
        header.addView(column("Size", Listing.SortKey.SIZE), weight(2));
        header.addView(column("Type", Listing.SortKey.TYPE), weight(2));
        header.addView(column("Modified", Listing.SortKey.MODIFIED), weight(3));
        addView(header);
        body = new FrameLayout(context);
        addView(body, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        empty = Ui.text(context, "", 14, Ui.DIM);
        empty.setGravity(Gravity.CENTER);
        setLayout(Mode.ICONS, 1);
    }

    private static LayoutParams weight(int w) {
        return new LayoutParams(0, LayoutParams.WRAP_CONTENT, w);
    }

    private View column(String name, Listing.SortKey key) {
        return Ui.button(getContext(), name, v -> {
            host.activate(this);
            host.sortBy(key);
        });
    }

    void setLayout(Mode newMode, int newZoom) {
        mode = newMode;
        zoom = Math.max(0, Math.min(ICON_DP.length - 1, newZoom));
        Context c = getContext();
        boolean hadFocus = list != null && list.hasFocus();
        body.removeAllViews();
        if (mode == Mode.DETAILS) {
            ListView l = new ListView(c);
            l.setDivider(null);
            list = l;
        } else {
            GridView g = new GridView(c);
            g.setNumColumns(GridView.AUTO_FIT);
            g.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
            g.setColumnWidth(Ui.dp(c, mode == Mode.ICONS ? ICON_DP[zoom] + 52
                    : ICON_DP[zoom] + 150));
            g.setHorizontalSpacing(Ui.dp(c, 4));
            g.setVerticalSpacing(Ui.dp(c, 4));
            list = g;
        }
        header.setVisibility(mode == Mode.DETAILS ? VISIBLE : GONE);
        // Only while the files have the focus: otherwise two things look focused at once.
        StateListDrawable selector = new StateListDrawable();
        selector.addState(new int[] {android.R.attr.state_focused}, Ui.box(c, 0, Ui.MINT));
        list.setSelector(selector);
        list.setDrawSelectorOnTop(true);
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, position, id) -> {
            host.activate(this);
            host.press(this, position);
        });
        list.setOnItemLongClickListener((p, v, position, id) -> {
            host.activate(this);
            host.longPress(this, position);
            return true;
        });
        list.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int position, long id) {
                if (pane != null && position < pane.items.size() && list.hasFocus()) {
                    pane.focused = pane.items.get(position).file;
                    host.focusMoved(PaneView.this);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> p) {}
        });
        list.setOnFocusChangeListener((v, focused) -> {
            if (!focused) return;
            host.activate(this);
            // The row that shows the ring must be the one actions apply to.
            list.post(this::syncFocused);
        });
        body.addView(list);
        body.addView(empty);
        if (hadFocus) focusOnceLaidOut(list);
        refresh();
        showFocused();
    }

    /** Puts the controller's place back on the row last used, such as a file just renamed. */
    void showFocused() {
        int at = indexOfFocused();
        if (at >= 0) list.setSelection(at);
    }

    private int indexOfFocused() {
        if (pane == null || pane.focused == null) return -1;
        for (int i = 0; i < pane.items.size(); i++) {
            if (pane.items.get(i).file.equals(pane.focused)) return i;
        }
        return -1;
    }

    private void syncFocused() {
        int at = list.getSelectedItemPosition();
        if (pane == null || !list.hasFocus() || at < 0 || at >= pane.items.size()) return;
        pane.focused = pane.items.get(at).file;
        host.focusMoved(this);
    }

    /** A new list has no size yet, and focus given to it then is lost again. */
    private static void focusOnceLaidOut(View view) {
        view.addOnLayoutChangeListener(new OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                    int oldLeft, int oldTop, int oldRight, int oldBottom) {
                v.removeOnLayoutChangeListener(this);
                v.post(v::requestFocus);
            }
        });
    }

    void bind(Pane p) {
        pane = p;
        refresh();
    }

    void refresh() {
        adapter.notifyDataSetChanged();
        boolean none = pane == null || pane.items.isEmpty();
        empty.setText(none && pane != null ? pane.message : "");
    }

    private View cell(Listing.Item item) {
        Context c = getContext();
        int size = Ui.dp(c, ICON_DP[mode == Mode.DETAILS ? 0 : zoom]);
        ImageView icon = new ImageView(c);
        icon.setImageDrawable(new FileIcon(item.name, item.directory));
        TextView name = Ui.line(c, item.name, 13, Ui.TEXT);
        LinearLayout cell = mode == Mode.ICONS ? Ui.column(c) : Ui.row(c);
        cell.setPadding(Ui.dp(c, 6), Ui.dp(c, 4), Ui.dp(c, 6), Ui.dp(c, 4));
        if (mode != Mode.DETAILS) cell.addView(icon, new LayoutParams(size, size));
        if (mode == Mode.ICONS) {
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            name.setSingleLine(false);
            name.setMaxLines(2);
            name.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.addView(name, new LayoutParams(LayoutParams.MATCH_PARENT,
                    LayoutParams.WRAP_CONTENT));
        } else if (mode == Mode.COMPACT) {
            cell.addView(name);
        } else {
            LinearLayout first = Ui.row(c);
            first.addView(icon, new LayoutParams(size, size));
            first.addView(name);
            cell.addView(first, weight(5));
            cell.addView(Ui.line(c, item.directory ? "" : Formatter.formatShortFileSize(c,
                    item.size), 12, Ui.DIM), weight(2));
            Trash.Entry entry = pane.trashed.get(item.file);
            String type = entry != null
                    ? (entry.original == null ? "unknown place" : entry.original.getParent())
                    : item.directory ? "Folder" : item.extension().toUpperCase(Locale.ROOT);
            cell.addView(Ui.line(c, type, 12, Ui.DIM), weight(2));
            long when = entry != null ? entry.deletedAt : item.modified;
            cell.addView(Ui.line(c, DateFormat.getDateFormat(c).format(when) + " "
                    + DateFormat.getTimeFormat(c).format(when), 12, Ui.DIM), weight(3));
        }
        if (pane.selected.contains(item.file)) {
            cell.setBackground(Ui.box(c, Ui.PANEL, Ui.SKY));
        }
        cell.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        return cell;
    }
}
