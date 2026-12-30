// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Insets;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.text.InputType;
import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.widget.AbsListView;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.doitos.explorer.core.FileOps;
import org.doitos.explorer.core.InstallGate;
import org.doitos.explorer.core.Listing;
import org.doitos.explorer.core.Paths2;
import org.doitos.explorer.core.Progress;
import org.doitos.explorer.core.Trash;
import org.doitos.explorer.core.Zips;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The one window: toolbar, tabs, places, one or two panes, info panel and status bar. */
public final class MainActivity extends Activity implements PaneView.Host {
    private static final int SEARCH_LIMIT = 2000;

    private static final class Tab {
        final Pane[] panes = new Pane[2];
        boolean split;
        int active;

        Tab(File start) {
            panes[0] = new Pane(start);
        }
    }

    private Volumes volumes;
    private FileOps ops;
    private Jobs jobs;
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private SharedPreferences prefs;

    private final List<Tab> tabs = new ArrayList<>();
    private int tab;
    private final List<File> clipboard = new ArrayList<>();
    private boolean clipboardMoves;

    private PaneView.Mode mode;
    private int zoom;
    private boolean showHidden;
    private boolean showInfo;
    private Listing.SortKey sortKey;
    private boolean descending;

    private LinearLayout tabStrip;
    private LinearLayout places;
    private LinearLayout crumbs;
    private HorizontalScrollView crumbScroll;
    private EditText address;
    private EditText search;
    private final PaneView[] views = new PaneView[2];
    private LinearLayout info;
    private View infoScroll;
    private TextView status;
    private TextView free;
    private View back;
    private View forward;
    private View up;
    private final View[] modeButtons = new View[3];
    private View splitButton;
    private View infoButton;

    private boolean mousePointer;
    private int mouseMeta;
    private boolean swallowGesture;
    private long lastClickTime;
    private File lastClick;
    private boolean asked;

    private final BroadcastReceiver drives = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            drivesChanged();
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        volumes = new Volumes(this);
        ops = new FileOps(volumes);
        jobs = new Jobs(this);
        prefs = getPreferences(MODE_PRIVATE);
        mode = PaneView.Mode.values()[Math.max(0, Math.min(2, prefs.getInt("mode", 0)))];
        zoom = prefs.getInt("zoom", 2);
        showHidden = prefs.getBoolean("hidden", false);
        showInfo = prefs.getBoolean("info", true);
        sortKey = Listing.SortKey.values()[Math.max(0, Math.min(3, prefs.getInt("sort", 0)))];
        descending = prefs.getBoolean("descending", false);
        tabs.add(new Tab(volumes.home()));
        build();

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_MEDIA_MOUNTED);
        filter.addAction(Intent.ACTION_MEDIA_UNMOUNTED);
        filter.addAction(Intent.ACTION_MEDIA_REMOVED);
        filter.addAction(Intent.ACTION_MEDIA_BAD_REMOVAL);
        filter.addAction(Intent.ACTION_MEDIA_EJECT);
        filter.addDataScheme("file");
        registerReceiver(drives, filter, Context.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Environment.isExternalStorageManager() && !asked) {
            asked = true;
            askForFiles();
        }
        drivesChanged();
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(drives);
        jobs.close();
        loader.shutdownNow();
        super.onDestroy();
    }

    /** DOIT OS is meant to grant this itself; until then the person is asked. */
    private void askForFiles() {
        new AlertDialog.Builder(this).setTitle("File access needed")
                .setMessage("Doit explorer needs \"All files access\" to show your files.")
                .setPositiveButton("Open settings", (d, w) -> {
                    try {
                        startActivity(new Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:" + getPackageName())));
                    } catch (ActivityNotFoundException e) {
                        toast("This system has no screen for that permission");
                    }
                })
                .setNegativeButton("Not now", null).show();
    }

    // ---- Layout ----

    private void build() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.INK);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });

        LinearLayout bar = Ui.row(this);
        bar.setBackgroundColor(Ui.NAVY);
        bar.setPadding(dp(4), dp(4), dp(4), dp(4));
        back = tool(bar, "←", "Back", v -> goBack());
        forward = tool(bar, "→", "Forward", v -> goForward());
        up = tool(bar, "↑", "Up", v -> goUp());
        String[] modes = {"Icons", "Compact", "Details"};
        for (int i = 0; i < 3; i++) {
            PaneView.Mode m = PaneView.Mode.values()[i];
            modeButtons[i] = tool(bar, modes[i], modes[i] + " view", v -> setMode(m));
        }
        crumbs = Ui.row(this);
        crumbScroll = new HorizontalScrollView(this);
        crumbScroll.addView(crumbs);
        bar.addView(crumbScroll, new LinearLayout.LayoutParams(0, -2, 1));
        address = field("Folder path", this::openTyped);
        bar.addView(address, new LinearLayout.LayoutParams(0, -2, 1));
        address.setVisibility(View.GONE);
        tool(bar, "✎", "Type a path", v -> editAddress());
        splitButton = tool(bar, "Split", "Split view", v -> toggleSplit());
        View terminal = tool(bar, "Terminal", "Terminal panel, planned", v -> terminal());
        terminal.setAlpha(.5f);
        infoButton = tool(bar, "Info", "Info panel", v -> toggleInfo());
        tool(bar, "Search", "Search file names", v -> openSearch());
        tool(bar, "☰", "Menu", v -> menu());
        tool(bar, "×", "Close", v -> finish());
        root.addView(bar);

        search = field("Search file names in this folder and below", this::runSearch);
        search.setVisibility(View.GONE);
        root.addView(search);

        tabStrip = Ui.row(this);
        root.addView(tabStrip);

        LinearLayout middle = Ui.row(this);
        middle.setGravity(Gravity.TOP);
        places = Ui.column(this);
        places.setPadding(dp(4), dp(4), dp(4), dp(4));
        ScrollView side = new ScrollView(this);
        side.addView(places);
        middle.addView(side, new LinearLayout.LayoutParams(dp(150), -1));
        for (int i = 0; i < 2; i++) {
            views[i] = new PaneView(this, this);
            middle.addView(views[i], new LinearLayout.LayoutParams(0, -1, 1));
        }
        info = Ui.column(this);
        info.setPadding(dp(8), dp(8), dp(8), dp(8));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(info);
        infoScroll = scroll;
        middle.addView(scroll, new LinearLayout.LayoutParams(dp(190), -1));
        root.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bottom = Ui.row(this);
        bottom.setBackgroundColor(Ui.NAVY);
        bottom.setPadding(dp(8), dp(2), dp(8), dp(2));
        status = Ui.line(this, "", 12, Ui.TEXT);
        bottom.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        bottom.addView(Ui.text(this, "Zoom ", 12, Ui.DIM));
        tool(bottom, "−", "Zoom out", v -> setZoom(zoom - 1));
        tool(bottom, "+", "Zoom in", v -> setZoom(zoom + 1));
        free = Ui.text(this, "", 12, Ui.DIM);
        free.setPadding(dp(8), 0, 0, 0);
        bottom.addView(free);
        root.addView(bottom);

        setContentView(root);
        for (PaneView v : views) v.setLayout(mode, zoom);
        showTab();
        views[0].list.requestFocus();
    }

    private View tool(LinearLayout bar, String label, String described, View.OnClickListener click) {
        View b = Ui.button(this, label, click);
        b.setContentDescription(described);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(dp(2), 0, dp(2), 0);
        bar.addView(b, p);
        return b;
    }

    private EditText field(String hint, java.util.function.Consumer<String> done) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(14);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        e.setOnEditorActionListener((v, action, event) -> {
            if (event == null || event.getAction() == KeyEvent.ACTION_DOWN) {
                done.accept(v.getText().toString());
            }
            return true;
        });
        return e;
    }

    private int dp(int v) {
        return Ui.dp(this, v);
    }

    // ---- State ----

    private Tab current() {
        return tabs.get(tab);
    }

    private Pane pane() {
        return current().panes[current().active];
    }

    private PaneView view() {
        return views[current().active];
    }

    private void showTab() {
        Tab t = current();
        for (int i = 0; i < 2; i++) {
            boolean visible = i == 0 || t.split;
            views[i].setVisibility(visible ? View.VISIBLE : View.GONE);
            if (visible) {
                views[i].bind(t.panes[i]);
                load(views[i]);
            } else {
                views[i].bind(null);
            }
        }
        keepFocus();
        showChrome();
    }

    /**
     * The places, tabs and path are redrawn when they change. If the controller is on one of
     * them, move it to the files first so it does not jump somewhere unexpected.
     */
    private void keepFocus() {
        if (places.hasFocus() || tabStrip.hasFocus() || crumbs.hasFocus()) {
            view().list.requestFocus();
        }
    }

    /** Everything around the panes. */
    private void showChrome() {
        Tab t = current();
        for (int i = 0; i < 2; i++) {
            views[i].setBackground(Ui.box(this, Ui.INK, t.split && i == t.active ? Ui.SKY : 0));
        }
        tabStrip.removeAllViews();
        for (int i = 0; i < tabs.size(); i++) {
            int index = i;
            Pane p = tabs.get(i).panes[tabs.get(i).active];
            View b = tool(tabStrip, title(p.loc()), "Tab " + (i + 1), v -> selectTab(index));
            if (i == tab) b.setBackground(Ui.focusable(this, Ui.PANEL));
        }
        tool(tabStrip, "+", "New tab", v -> newTab(currentDir()));
        if (tabs.size() > 1) tool(tabStrip, "Close tab", "Close tab", v -> closeTab());

        Pane p = pane();
        back.setAlpha(p.history.canBack() ? 1 : .4f);
        forward.setAlpha(p.history.canForward() ? 1 : .4f);
        up.setAlpha(parentOf(p.loc()) != null ? 1 : .4f);
        for (int i = 0; i < 3; i++) highlight(modeButtons[i], mode.ordinal() == i);
        highlight(splitButton, t.split);
        highlight(infoButton, showInfo);
        infoScroll.setVisibility(showInfo ? View.VISIBLE : View.GONE);
        showCrumbs();
        showPlaces();
        showSelection();
    }

    private void highlight(View button, boolean on) {
        button.setBackground(Ui.focusable(this, on ? Ui.PANEL : Ui.NAVY));
        ((TextView) button).setTextColor(on ? Ui.MINT : Ui.TEXT);
    }

    private String title(Pane.Loc loc) {
        if (loc.dir() != null && loc.query() == null) {
            Volumes.Volume v = volumes.volumeOf(loc.dir());
            if (v != null && v.root.equals(loc.dir())) return v.primary ? "Home" : v.label;
        }
        return loc.title();
    }

    private void showCrumbs() {
        crumbs.removeAllViews();
        address.setVisibility(View.GONE);
        crumbScroll.setVisibility(View.VISIBLE);
        Pane.Loc loc = pane().loc();
        if (loc.trash() || loc.query() != null) {
            crumbs.addView(Ui.text(this, title(loc), 14, Ui.TEXT));
            return;
        }
        Volumes.Volume v = volumes.volumeOf(loc.dir());
        List<File> chain = new ArrayList<>();
        for (File f = loc.dir(); f != null; f = f.getParentFile()) {
            chain.add(0, f);
            if (v == null || f.equals(v.root)) break;
        }
        for (File f : chain) {
            tool(crumbs, title(Pane.Loc.folder(f)), f.getPath(),
                    x -> navigate(Pane.Loc.folder(f)));
        }
        crumbScroll.post(() -> crumbScroll.fullScroll(View.FOCUS_RIGHT));
    }

    private void showPlaces() {
        places.removeAllViews();
        File home = volumes.home();
        heading("Places");
        place("Home", home);
        for (String[] p : new String[][] {{"Downloads", Environment.DIRECTORY_DOWNLOADS},
                {"Pictures", Environment.DIRECTORY_PICTURES},
                {"Videos", Environment.DIRECTORY_MOVIES},
                {"Music", Environment.DIRECTORY_MUSIC}}) {
            File dir = new File(home, p[1]);
            if (dir.isDirectory()) place(p[0], dir);
        }
        planned("Shared", "A folder that every account on the box can see needs support from "
                + "DOIT OS. It does not exist yet.");
        entry("Trash", pane().loc().trash(), v -> navigate(Pane.Loc.inTrash()));
        heading("Remote");
        planned("Network", "Network shares need support from DOIT OS. They are not built. This "
                + "app has no network access.");
        heading("Devices");
        for (Volumes.Volume v : volumes.all()) place(v.label, v.root);
    }

    private void heading(String text) {
        TextView t = Ui.text(this, text, 11, Ui.DIM);
        t.setPadding(dp(6), dp(8), 0, dp(2));
        places.addView(t);
    }

    private View entry(String label, boolean here, View.OnClickListener click) {
        android.widget.Button b = Ui.button(this, label, click);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setBackground(Ui.focusable(this, here ? Ui.PANEL : Ui.INK));
        places.addView(b, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    private void place(String label, File dir) {
        Pane.Loc loc = pane().loc();
        entry(label, loc.query() == null && dir.equals(loc.dir()),
                v -> navigate(Pane.Loc.folder(dir)));
    }

    private void planned(String label, String why) {
        entry(label, false, v -> message(label + " (planned)", why)).setAlpha(.5f);
    }

    // ---- Loading ----

    private void load(PaneView view) {
        Pane p = view.pane;
        if (p == null) return;
        int generation = ++p.generation;
        Pane.Loc loc = p.loc();
        Listing.SortKey key = sortKey;
        boolean down = descending;
        boolean hidden = showHidden;
        List<Volumes.Volume> all = volumes.all();
        // Info panel buttons hold the old files, so they go now, focused or not.
        p.refocus |= view.list.hasFocus() || (view == view()
                && (info.hasFocus() || places.hasFocus() || tabStrip.hasFocus()
                || crumbs.hasFocus()));
        p.beginLoad();
        view.refresh();
        if (p == pane()) {
            if (info.hasFocus()) view.list.requestFocus();
            info.removeAllViews();
            showSelection();
        }
        loader.execute(() -> {
            List<Listing.Item> found = new ArrayList<>();
            List<Trash.Entry> trash = new ArrayList<>();
            String message = "Empty";
            Progress stop = new Progress() {
                @Override
                public boolean cancelled() {
                    return generation != p.generation;
                }
            };
            if (stop.cancelled()) return;
            if (loc.trash()) {
                for (Volumes.Volume v : all) trash.addAll(new Trash(v.root).list());
                for (Trash.Entry e : trash) found.add(new Listing.Item(e.file));
                message = "Trash is empty";
            } else if (!Environment.isExternalStorageManager()) {
                message = "No file access yet. Use the menu to allow it.";
            } else if (loc.query() != null) {
                found = Listing.search(loc.dir(), loc.query(), hidden, SEARCH_LIMIT, stop);
                Listing.sort(found, key, down);
                message = "No file names match";
            } else {
                List<Listing.Item> listed = Listing.list(loc.dir(), hidden, key, down);
                if (listed == null) message = "This folder cannot be read";
                else found = listed;
            }
            List<Listing.Item> items = found;
            String text = message;
            runOnUiThread(() -> {
                if (generation != p.generation || isDestroyed()) return;
                p.finishLoad(items, trash, text);
                if (view.pane == p) {
                    view.refresh();
                    view.showFocused();
                    if (p.refocus && view == view()) focusFiles(view);
                }
                showSelection();
                if (loc.query() != null && items.size() >= SEARCH_LIMIT) {
                    toast("Only the first " + SEARCH_LIMIT + " matches are shown");
                }
            });
        });
    }

    /**
     * Posted, so that it runs after the new rows are laid out: focus given to a list with no size
     * yet is lost again. At start the window may not be ready either, so the wish stays until it
     * is, and {@link #onWindowFocusChanged} tries again.
     */
    private void focusFiles(PaneView view) {
        view.list.post(() -> {
            Pane p = view.pane;
            if (p == null || p.loading || !p.refocus || view != view() || !hasWindowFocus()) {
                return;
            }
            p.refocus = false;
            view.list.requestFocus();
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !tabs.isEmpty()) focusFiles(view());
    }

    private void reload() {
        for (PaneView v : views) {
            if (v.pane != null) load(v);
        }
        showChrome();
    }

    private void drivesChanged() {
        volumes.refresh();
        for (Tab t : tabs) {
            for (Pane p : t.panes) {
                if (p != null && !p.loc().trash() && volumes.volumeOf(p.loc().dir()) == null) {
                    p.history.go(Pane.Loc.folder(volumes.home()));
                    p.clearSelection();
                }
            }
        }
        reload();
    }

    // ---- Moving around ----

    private File currentDir() {
        File dir = pane().loc().dir();
        return dir != null ? dir : volumes.home();
    }

    private void navigate(Pane.Loc loc) {
        if (!loc.trash()) {
            if (volumes.volumeOf(loc.dir()) == null) {
                toast("Only this account's storage and drives can be opened");
                return;
            }
            if (!loc.dir().isDirectory()) {
                toast("That folder is not there");
                return;
            }
        }
        pane().history.go(loc);
        moved();
    }

    private void moved() {
        pane().clearSelection();
        pane().focused = null;
        // Wherever this was asked from (a button, the path box, search), go on to the files.
        pane().refocus = true;
        search.setVisibility(View.GONE);
        load(view());
        view().list.setSelection(0);
        keepFocus();
        showChrome();
    }

    private void goBack() {
        pane().history.back();
        moved();
    }

    private void goForward() {
        pane().history.forward();
        moved();
    }

    private File parentOf(Pane.Loc loc) {
        if (loc.trash()) return null;
        if (loc.query() != null) return loc.dir();
        Volumes.Volume v = volumes.volumeOf(loc.dir());
        if (v == null || v.root.equals(loc.dir())) return null;
        return loc.dir().getParentFile();
    }

    private void goUp() {
        File parent = parentOf(pane().loc());
        if (parent != null) navigate(Pane.Loc.folder(parent));
    }

    private void editAddress() {
        File dir = currentDir();
        crumbScroll.setVisibility(View.GONE);
        address.setVisibility(View.VISIBLE);
        address.setText(dir.getAbsolutePath());
        address.requestFocus();
        address.selectAll();
    }

    private void openTyped(String typed) {
        String path = typed.trim();
        if (path.isEmpty()) return;
        File dir = path.startsWith("/") ? new File(path) : new File(currentDir(), path);
        try {
            dir = dir.getCanonicalFile();
        } catch (IOException e) {
            toast("That path cannot be opened");
            return;
        }
        navigate(Pane.Loc.folder(dir));
    }

    private void openSearch() {
        search.setVisibility(View.VISIBLE);
        search.requestFocus();
    }

    private void runSearch(String text) {
        if (text.trim().isEmpty()) return;
        search.setText("");
        navigate(new Pane.Loc(currentDir(), text.trim(), false));
    }

    private void selectTab(int index) {
        tab = (index + tabs.size()) % tabs.size();
        showTab();
    }

    private void newTab(File dir) {
        tabs.add(new Tab(dir));
        selectTab(tabs.size() - 1);
    }

    private void closeTab() {
        if (tabs.size() == 1) {
            finish();
            return;
        }
        tabs.remove(tab);
        selectTab(Math.min(tab, tabs.size() - 1));
    }

    private void toggleSplit() {
        Tab t = current();
        t.split = !t.split;
        if (t.split && t.panes[1] == null) t.panes[1] = new Pane(currentDir());
        if (!t.split) t.active = 0;
        showTab();
    }

    private void toggleInfo() {
        showInfo = !showInfo;
        prefs.edit().putBoolean("info", showInfo).apply();
        showChrome();
    }

    private void terminal() {
        message("Terminal (planned)", "The terminal panel that follows your folder is not built. "
                + "It waits for the DOIT OS terminal.");
    }

    private void setMode(PaneView.Mode m) {
        mode = m;
        prefs.edit().putInt("mode", m.ordinal()).apply();
        for (PaneView v : views) v.setLayout(mode, zoom);
        showChrome();
    }

    private void setZoom(int z) {
        zoom = Math.max(0, Math.min(4, z));
        prefs.edit().putInt("zoom", zoom).apply();
        for (PaneView v : views) v.setLayout(mode, zoom);
    }

    private void setSort(Listing.SortKey key, boolean down) {
        sortKey = key;
        descending = down;
        prefs.edit().putInt("sort", key.ordinal()).putBoolean("descending", down).apply();
        reload();
    }

    private void toggleHidden() {
        showHidden = !showHidden;
        prefs.edit().putBoolean("hidden", showHidden).apply();
        reload();
    }

    // ---- Selecting and opening ----

    @Override
    public void activate(PaneView v) {
        int index = v == views[0] ? 0 : 1;
        if (current().active != index) {
            current().active = index;
            showChrome();
        }
    }

    @Override
    public void sortBy(Listing.SortKey key) {
        setSort(key, key == sortKey && !descending);
    }

    @Override
    public void focusMoved(PaneView v) {
        showSelection();
    }

    @Override
    public void longPress(PaneView v, int position) {
        if (mousePointer) return;
        pane().selecting = true;
        toggle(position);
    }

    /** A mouse selects on one click and opens on two. A controller or finger opens. */
    @Override
    public void press(PaneView v, int position) {
        Pane p = pane();
        if (position >= p.items.size()) return;
        Listing.Item item = p.items.get(position);
        p.focused = item.file;
        boolean ctrl = (mouseMeta & KeyEvent.META_CTRL_ON) != 0;
        boolean shift = (mouseMeta & KeyEvent.META_SHIFT_ON) != 0;
        if (mousePointer && shift && p.anchor >= 0 && p.anchor < p.items.size()) {
            p.selected.clear();
            for (int i = Math.min(p.anchor, position); i <= Math.max(p.anchor, position); i++) {
                p.selected.add(p.items.get(i).file);
            }
        } else if (mousePointer && ctrl) {
            toggle(position);
            return;
        } else if (mousePointer) {
            long now = System.currentTimeMillis();
            boolean twice = item.file.equals(lastClick)
                    && now - lastClickTime < ViewConfiguration.getDoubleTapTimeout();
            lastClick = item.file;
            lastClickTime = now;
            if (twice) {
                open(item.file);
                return;
            }
            p.selected.clear();
            p.selected.add(item.file);
            p.anchor = position;
        } else if (p.selecting) {
            toggle(position);
            return;
        } else {
            open(item.file);
            return;
        }
        v.refresh();
        showSelection();
    }

    private void toggle(int position) {
        Pane p = pane();
        if (position < 0 || position >= p.items.size()) return;
        File f = p.items.get(position).file;
        if (!p.selected.remove(f)) p.selected.add(f);
        if (p.selected.isEmpty()) p.selecting = false;
        p.anchor = position;
        // With a mouse nothing else marks the row, so an unselected item must not stay a target.
        p.focused = mousePointer && p.selected.isEmpty() ? null : f;
        view().refresh();
        showSelection();
    }

    private void selectAll() {
        for (Listing.Item i : pane().items) pane().selected.add(i.file);
        pane().selecting = !pane().selected.isEmpty();
        view().refresh();
        showSelection();
    }

    private void clearSelection() {
        pane().clearSelection();
        view().refresh();
        showSelection();
    }

    private void open(File file) {
        if (pane().loc().trash()) {
            toast("Restore it first");
        } else if (file.isDirectory()) {
            navigate(Pane.Loc.folder(file));
        } else if (Listing.extensionOf(file.getName()).equals("zip")) {
            new AlertDialog.Builder(this).setTitle(file.getName())
                    .setPositiveButton("Unzip here", (d, w) -> unzip(file))
                    .setNeutralButton("Open with…", (d, w) -> send(file, true))
                    .setNegativeButton("Cancel", null).show();
        } else {
            // send() puts app packages on standby.
            send(file, false);
        }
    }

    private void send(File file, boolean choose) {
        if (InstallGate.isPackage(file)) {
            standby(file);
            return;
        }
        Uri uri = OpenProvider.uriFor(file);
        Intent view = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, OpenProvider.typeOf(file.getName()))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        view.setClipData(ClipData.newRawUri(file.getName(), uri));
        try {
            startActivity(choose ? Intent.createChooser(view, "Open with") : view);
        } catch (ActivityNotFoundException e) {
            toast("You need an app that opens this first");
        }
    }

    /** Nothing here can install: see {@link InstallGate}. The file simply stays where it is. */
    private void standby(File file) {
        message("On standby, not installed", file.getName() + " is an app package, or holds one.\n\n"
                + "An app installs only for an account shown to be an adult's, and DOIT OS "
                + "cannot show that yet. Parent approval and installing from a file are planned. "
                + "The file stays here.");
    }

    // ---- File actions ----

    private boolean haveTargets(List<File> targets) {
        if (targets.isEmpty()) toast("Nothing is selected");
        return !targets.isEmpty();
    }

    private void cut(boolean move) {
        if (pane().loc().trash()) return;
        List<File> targets = pane().targets();
        if (!haveTargets(targets)) return;
        clipboard.clear();
        clipboard.addAll(targets);
        clipboardMoves = move;
        clearSelection();
        toast((move ? "Ready to move " : "Ready to copy ") + targets.size()
                + ". Go to a folder and paste.");
    }

    private void paste() {
        if (clipboard.isEmpty()) {
            toast("Nothing to paste");
            return;
        }
        if (pane().loc().trash() || pane().loc().query() != null) {
            toast("Open a folder to paste into");
            return;
        }
        transfer(new ArrayList<>(clipboard), currentDir(), clipboardMoves);
    }

    private void transfer(List<File> sources, File dest, boolean move) {
        jobs.start(move ? "Moving" : "Copying", (progress, conflicts) -> {
            FileOps.Result r = ops.transfer(sources, dest, move, conflicts, progress);
            if (r.cancelled) r.errors.add(0, "Stopped. Items not finished are where they were.");
            return r.errors;
        }, () -> {
            if (move) clipboard.clear();
            clearSelection();
            reload();
        });
    }

    private void toOtherPane(boolean move) {
        Tab t = current();
        List<File> targets = pane().targets();
        if (!t.split || !haveTargets(targets)) return;
        Pane other = t.panes[1 - t.active];
        if (other.loc().trash() || other.loc().query() != null) {
            toast("Open a folder in the other side first");
            return;
        }
        transfer(targets, other.loc().dir(), move);
    }

    private void rename() {
        List<File> targets = pane().targets();
        if (pane().loc().trash() || !haveTargets(targets)) return;
        if (targets.size() > 1) {
            toast("Rename one at a time");
            return;
        }
        File f = targets.get(0);
        ask("Rename", f.getName(), name -> {
            try {
                File renamed = ops.rename(f, name);
                clearSelection();
                pane().focused = renamed;
                reload();
            } catch (IOException e) {
                message("Not renamed", FileOps.describe(e));
            }
        });
    }

    private void newFolder() {
        if (pane().loc().trash() || pane().loc().query() != null) return;
        File dir = currentDir();
        ask("New folder", "", name -> {
            try {
                pane().focused = ops.newFolder(dir, name);
                reload();
            } catch (IOException e) {
                message("Folder not made", FileOps.describe(e));
            }
        });
    }

    private void trash() {
        if (pane().loc().trash()) {
            deleteForever(pane().targets());
            return;
        }
        List<File> targets = pane().targets();
        if (!haveTargets(targets)) return;
        jobs.start("Moving to Trash", (progress, conflicts) -> {
            List<String> problems = new ArrayList<>();
            for (File f : targets) {
                if (progress.cancelled()) break;
                progress.step(f.getName());
                try {
                    Trash trash = volumes.trashFor(f);
                    if (trash == null) throw new IOException("there is no Trash for it");
                    trash.put(f);
                } catch (IOException e) {
                    problems.add(f.getName() + ": " + FileOps.describe(e));
                }
            }
            return problems;
        }, () -> {
            clearSelection();
            reload();
        });
    }

    private void deleteForever(List<File> targets) {
        if (!haveTargets(targets)) return;
        Pane p = pane();
        boolean inTrash = p.loc().trash();
        List<Trash.Entry> entries = new ArrayList<>();
        for (File f : targets) {
            Trash.Entry e = p.trashed.get(f);
            if (e != null) entries.add(e);
        }
        confirmDelete(describe(targets), (progress, conflicts) -> {
            List<String> problems = new ArrayList<>();
            if (inTrash) {
                for (Trash.Entry e : entries) {
                    if (progress.cancelled()) break;
                    try {
                        e.trash.deleteForever(e, progress);
                    } catch (IOException x) {
                        problems.add(e.file.getName() + ": " + FileOps.describe(x));
                    }
                }
            } else {
                for (File f : targets) {
                    if (progress.cancelled()) break;
                    Volumes.Volume v = volumes.volumeOf(f.getParentFile());
                    try {
                        if (v == null) throw new IOException("it is not on this account's drives");
                        Paths2.deleteTree(f, progress);
                    } catch (IOException x) {
                        problems.add(f.getName() + ": " + FileOps.describe(x));
                    }
                }
            }
            return problems;
        });
    }

    private void emptyTrash() {
        List<Volumes.Volume> all = volumes.all();
        confirmDelete("everything in the Trash", (progress, conflicts) -> {
            List<String> problems = new ArrayList<>();
            for (Volumes.Volume v : all) {
                Trash trash = new Trash(v.root);
                for (Trash.Entry e : trash.list()) {
                    if (progress.cancelled()) return problems;
                    try {
                        trash.deleteForever(e, progress);
                    } catch (IOException x) {
                        problems.add(e.file.getName() + ": " + FileOps.describe(x));
                    }
                }
            }
            return problems;
        });
    }

    private void confirmDelete(String what, Jobs.Job job) {
        AlertDialog d = new AlertDialog.Builder(this).setTitle("Delete for good?")
                .setMessage("Delete " + what + "? This cannot be undone.")
                .setNegativeButton("Keep", null)
                .setPositiveButton("Delete", (x, w) -> jobs.start("Deleting", job, () -> {
                    clearSelection();
                    reload();
                })).show();
        // A controller press must not delete by accident.
        d.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
    }

    private static String describe(List<File> files) {
        return files.size() == 1 ? "\"" + files.get(0).getName() + "\""
                : files.size() + " items";
    }

    private void restore() {
        Pane p = pane();
        List<Trash.Entry> entries = new ArrayList<>();
        for (File f : p.targets()) {
            Trash.Entry e = p.trashed.get(f);
            if (e != null) entries.add(e);
        }
        if (entries.isEmpty()) return;
        jobs.start("Restoring", (progress, conflicts) -> {
            List<String> problems = new ArrayList<>();
            for (Trash.Entry e : entries) {
                if (progress.cancelled()) break;
                try {
                    e.trash.restore(e);
                } catch (IOException x) {
                    problems.add(e.file.getName() + ": " + FileOps.describe(x));
                }
            }
            return problems;
        }, () -> {
            clearSelection();
            reload();
        });
    }

    private void zip() {
        List<File> targets = pane().targets();
        if (pane().loc().trash() || !haveTargets(targets)) return;
        File dir = pane().loc().query() == null ? currentDir() : targets.get(0).getParentFile();
        String start = targets.size() == 1 ? targets.get(0).getName() : "Files";
        ask("Zip", start + ".zip", name -> {
            String full = name.endsWith(".zip") ? name : name + ".zip";
            jobs.start("Zipping", (progress, conflicts) -> {
                Zips.zip(targets, dir, full, progress);
                return List.of();
            }, () -> {
                clearSelection();
                reload();
            });
        });
    }

    private void unzip(File file) {
        jobs.start("Unzipping", (progress, conflicts) -> {
            Zips.unzip(file, file.getParentFile(), progress);
            return List.of();
        }, () -> {
            clearSelection();
            reload();
        });
    }

    // ---- Menus, info and status ----

    private static final class Action {
        final String label;
        final Runnable run;

        Action(String label, Runnable run) {
            this.label = label;
            this.run = run;
        }
    }

    private List<Action> fileActions() {
        List<Action> a = new ArrayList<>();
        Pane p = pane();
        List<File> targets = p.targets();
        if (targets.isEmpty()) return a;
        if (p.loc().trash()) {
            a.add(new Action("Restore", this::restore));
            a.add(new Action("Delete for good", () -> deleteForever(p.targets())));
            return a;
        }
        File one = targets.size() == 1 ? targets.get(0) : null;
        if (one != null && one.isDirectory()) {
            a.add(new Action("Open", () -> open(one)));
            a.add(new Action("Open in new tab", () -> newTab(one)));
        } else if (one != null && !InstallGate.hasPackageName(one.getName())) {
            a.add(new Action("Open with…", () -> send(one, true)));
        }
        a.add(new Action("Copy", () -> cut(false)));
        a.add(new Action("Move", () -> cut(true)));
        if (current().split) {
            a.add(new Action("Copy to other side", () -> toOtherPane(false)));
            a.add(new Action("Move to other side", () -> toOtherPane(true)));
        }
        if (one != null) a.add(new Action("Rename", this::rename));
        a.add(new Action("Zip", this::zip));
        if (one != null && Listing.extensionOf(one.getName()).equals("zip")) {
            a.add(new Action("Unzip here", () -> unzip(one)));
        }
        a.add(new Action("Move to Trash", this::trash));
        a.add(new Action("Delete for good", () -> deleteForever(pane().targets())));
        return a;
    }

    private List<Action> viewActions() {
        List<Action> a = new ArrayList<>();
        Pane p = pane();
        if (!p.loc().trash() && p.loc().query() == null) {
            if (!clipboard.isEmpty()) {
                a.add(new Action("Paste " + clipboard.size(), this::paste));
            }
            a.add(new Action("New folder", this::newFolder));
        }
        if (p.loc().trash()) a.add(new Action("Empty Trash", this::emptyTrash));
        a.add(new Action("Select all", this::selectAll));
        a.add(new Action("Clear selection", this::clearSelection));
        a.add(new Action((showHidden ? "Hide" : "Show") + " hidden files", this::toggleHidden));
        a.add(new Action("Sort by…", this::sortMenu));
        a.add(new Action("Refresh", this::drivesChanged));
        if (!Environment.isExternalStorageManager()) {
            a.add(new Action("Allow file access", this::askForFiles));
        }
        return a;
    }

    private void menu() {
        List<Action> a = fileActions();
        a.addAll(viewActions());
        String[] labels = new String[a.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = a.get(i).label;
        List<File> targets = pane().targets();
        new AlertDialog.Builder(this)
                .setTitle(targets.isEmpty() ? title(pane().loc()) : describe(targets))
                .setItems(labels, (d, which) -> a.get(which).run.run())
                .show();
    }

    private void sortMenu() {
        String[] labels = {"Name", "Size", "Type", "Date modified", "Reverse the order"};
        new AlertDialog.Builder(this).setTitle("Sort by").setItems(labels, (d, which) -> {
            if (which == 4) setSort(sortKey, !descending);
            else setSort(Listing.SortKey.values()[which], false);
        }).show();
    }

    /** The status bar and the info panel. */
    private void showSelection() {
        Pane p = pane();
        String text = p.loading ? "Loading…" : Pane.count(p.items.size());
        if (p.selected.size() == 1) {
            text += " · " + p.selected.iterator().next().getName() + " selected";
        } else if (p.selected.size() > 1) {
            text += " · " + p.selected.size() + " selected";
        }
        if (!clipboard.isEmpty()) {
            text += " · " + clipboard.size() + " to " + (clipboardMoves ? "move" : "copy");
        }
        status.setText(text);
        free.setText(Formatter.formatShortFileSize(this, currentDir().getUsableSpace()) + " free");
        if (!showInfo) return;

        // Rebuilding under the controller focus would lose it.
        if (info.hasFocus()) return;
        info.removeAllViews();
        List<File> targets = p.targets();
        File one = targets.size() == 1 ? targets.get(0) : null;
        if (targets.isEmpty()) {
            info.addView(Ui.text(this, title(p.loc()), 14, Ui.TEXT));
        } else {
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(one == null ? new FileIcon("", true)
                    : new FileIcon(one.getName(), one.isDirectory()));
            info.addView(icon, new LinearLayout.LayoutParams(-1, dp(90)));
            TextView name = Ui.text(this, one == null ? describe(targets) : one.getName(), 14,
                    Ui.TEXT);
            name.setGravity(Gravity.CENTER_HORIZONTAL);
            info.addView(name, new LinearLayout.LayoutParams(-1, -2));
        }
        if (one != null) {
            Trash.Entry entry = p.trashed.get(one);
            String details = one.isDirectory() ? "Folder"
                    : Formatter.formatShortFileSize(this, one.length()) + " "
                    + Listing.extensionOf(one.getName()) + " file";
            details += "\n" + DateFormat.getMediumDateFormat(this).format(one.lastModified());
            if (entry != null) {
                details += "\nWas: " + (entry.original == null ? "unknown"
                        : entry.original.getPath());
            }
            info.addView(Ui.text(this, details, 12, Ui.DIM));
            if (InstallGate.hasPackageName(one.getName())) {
                info.addView(Ui.text(this, "On standby: cannot be installed yet", 12,
                        Ui.WARNING));
            }
        }
        List<Action> actions = targets.isEmpty() ? viewActions() : fileActions();
        for (Action a : actions) {
            info.addView(Ui.button(this, a.label, v -> {
                v.clearFocus();
                a.run.run();
            }), new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private void ask(String title, String start, java.util.function.Consumer<String> done) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setText(start);
        int dot = start.lastIndexOf('.');
        e.setSelection(0, dot > 0 ? dot : start.length());
        e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(title).setView(e)
                .setPositiveButton("OK", (d, w) -> done.accept(e.getText().toString()))
                .setNegativeButton("Cancel", null).show();
        // Enter, or the on-screen keyboard's tick, means OK. It must not just move to Cancel.
        e.setOnEditorActionListener((v, action, event) -> {
            if ((event == null || event.getAction() == KeyEvent.ACTION_DOWN)
                    && dialog.isShowing()) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            }
            return true;
        });
        e.requestFocus();
    }

    private void message(String title, String text) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(text)
                .setPositiveButton("OK", null).show();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    // ---- Mouse, keyboard and controller ----

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            mousePointer = e.getToolType(0) == MotionEvent.TOOL_TYPE_MOUSE;
            mouseMeta = e.getMetaState();
            swallowGesture = false;
            int buttons = e.getButtonState();
            boolean right = (buttons & MotionEvent.BUTTON_SECONDARY) != 0;
            boolean middle = (buttons & MotionEvent.BUTTON_TERTIARY) != 0;
            if (mousePointer && (right || middle) && otherButton(e, right)) {
                swallowGesture = true;
            } else if (mousePointer && !right && !middle
                    && (mouseMeta & (KeyEvent.META_CTRL_ON | KeyEvent.META_SHIFT_ON)) == 0) {
                clickedEmptySpace(e);
            }
        }
        // The list must not also treat a right or middle click as a press.
        return swallowGesture || super.dispatchTouchEvent(e);
    }

    /** A plain click beside the files drops the selection, so that no hidden target remains. */
    private void clickedEmptySpace(MotionEvent e) {
        for (PaneView v : views) {
            if (v.pane == null) continue;
            Rect area = new Rect();
            if (v.list.getGlobalVisibleRect(area)
                    && area.contains((int) e.getX(), (int) e.getY())
                    && v.list.pointToPosition((int) e.getX() - area.left,
                            (int) e.getY() - area.top) < 0) {
                activate(v);
                v.pane.clearSelection();
                v.pane.focused = null;
                v.refresh();
                showSelection();
            }
        }
    }

    /** Right click: menu for what is under the pointer. Middle click: folder in a new tab. */
    private boolean otherButton(MotionEvent e, boolean right) {
        for (PaneView v : views) {
            if (v.pane == null) continue;
            Rect area = new Rect();
            AbsListView list = v.list;
            if (!list.getGlobalVisibleRect(area)
                    || !area.contains((int) e.getX(), (int) e.getY())) {
                continue;
            }
            activate(v);
            int position = list.pointToPosition((int) e.getX() - area.left,
                    (int) e.getY() - area.top);
            Pane p = v.pane;
            File under = position >= 0 && position < p.items.size()
                    ? p.items.get(position).file : null;
            if (right) {
                if (under == null) {
                    p.clearSelection();
                    p.focused = null;
                } else if (!p.selected.contains(under)) {
                    p.selected.clear();
                    p.selected.add(under);
                    p.focused = under;
                }
                v.refresh();
                showSelection();
                menu();
            } else if (under != null && under.isDirectory() && !p.loc().trash()) {
                newTab(under);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_SCROLL
                && (e.getMetaState() & KeyEvent.META_CTRL_ON) != 0) {
            float wheel = e.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if (wheel != 0) setZoom(zoom + (wheel > 0 ? 1 : -1));
            return true;
        }
        return super.dispatchGenericMotionEvent(e);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            mousePointer = false;
            mouseMeta = 0;
            if (shortcut(e)) return true;
        }
        return super.dispatchKeyEvent(e);
    }

    private boolean shortcut(KeyEvent e) {
        int key = e.getKeyCode();
        if (getCurrentFocus() instanceof EditText) {
            if (key != KeyEvent.KEYCODE_ESCAPE) return false;
            search.setVisibility(View.GONE);
            showCrumbs();
            view().list.requestFocus();
            return true;
        }
        if (e.isCtrlPressed()) {
            switch (key) {
                case KeyEvent.KEYCODE_C: cut(false); return true;
                case KeyEvent.KEYCODE_X: cut(true); return true;
                case KeyEvent.KEYCODE_V: paste(); return true;
                case KeyEvent.KEYCODE_A: selectAll(); return true;
                case KeyEvent.KEYCODE_H: toggleHidden(); return true;
                case KeyEvent.KEYCODE_T: newTab(currentDir()); return true;
                case KeyEvent.KEYCODE_W: closeTab(); return true;
                case KeyEvent.KEYCODE_F: openSearch(); return true;
                case KeyEvent.KEYCODE_L: editAddress(); return true;
                case KeyEvent.KEYCODE_1: setMode(PaneView.Mode.ICONS); return true;
                case KeyEvent.KEYCODE_2: setMode(PaneView.Mode.COMPACT); return true;
                case KeyEvent.KEYCODE_3: setMode(PaneView.Mode.DETAILS); return true;
                case KeyEvent.KEYCODE_PLUS:
                case KeyEvent.KEYCODE_EQUALS: setZoom(zoom + 1); return true;
                case KeyEvent.KEYCODE_MINUS: setZoom(zoom - 1); return true;
                case KeyEvent.KEYCODE_TAB: selectTab(tab + (e.isShiftPressed() ? -1 : 1));
                    return true;
                case KeyEvent.KEYCODE_N:
                    if (e.isShiftPressed()) newFolder();
                    return true;
                default: return false;
            }
        }
        if (e.isAltPressed()) {
            switch (key) {
                case KeyEvent.KEYCODE_DPAD_LEFT: goBack(); return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT: goForward(); return true;
                case KeyEvent.KEYCODE_DPAD_UP: goUp(); return true;
                default: return false;
            }
        }
        boolean onList = getCurrentFocus() instanceof AbsListView;
        switch (key) {
            case KeyEvent.KEYCODE_DEL: goUp(); return true;
            case KeyEvent.KEYCODE_FORWARD: goForward(); return true;
            case KeyEvent.KEYCODE_F2: rename(); return true;
            case KeyEvent.KEYCODE_F3: toggleSplit(); return true;
            case KeyEvent.KEYCODE_F4: terminal(); return true;
            case KeyEvent.KEYCODE_F5: drivesChanged(); return true;
            case KeyEvent.KEYCODE_F11: toggleInfo(); return true;
            case KeyEvent.KEYCODE_FORWARD_DEL:
                if (e.isShiftPressed()) deleteForever(pane().targets());
                else trash();
                return true;
            case KeyEvent.KEYCODE_ESCAPE: clearSelection(); return true;
            case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_BUTTON_X:
                if (!onList) return false;
                pane().selecting = true;
                toggle(view().list.getSelectedItemPosition());
                return true;
            case KeyEvent.KEYCODE_BUTTON_Y:
            case KeyEvent.KEYCODE_BUTTON_START:
            case KeyEvent.KEYCODE_MENU: menu(); return true;
            case KeyEvent.KEYCODE_BUTTON_L1: selectTab(tab - 1); return true;
            case KeyEvent.KEYCODE_BUTTON_R1: selectTab(tab + 1); return true;
            default: return false;
        }
    }

    /** Back, including a controller's B: clear the selection, then go back, then leave. */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (search.getVisibility() == View.VISIBLE) {
            search.setVisibility(View.GONE);
        } else if (!pane().selected.isEmpty() || pane().selecting) {
            clearSelection();
        } else if (pane().history.canBack()) {
            goBack();
        } else {
            super.onBackPressed();
        }
    }
}
