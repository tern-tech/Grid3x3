package io.github.tern_tech.grid3x3;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {

    private final List<ResolveInfo> apps = new ArrayList<>();
    private final LinearLayout[] slots = new LinearLayout[9];
    private final ImageView[] icons = new ImageView[9];
    private final TextView[] labels = new TextView[9];
    private LinearLayout root;
    private TextView pageText;
    private TextView softCenter;
    private int page = 0;
    private int homeSize = 0;          // slots used by Home pages
    private ResolveInfo held = null;   // app being moved
    private QuickPanel panel;
    private int pressedKey = -1;

    // ---------- Screen setup ----------
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(6, 6, 6, 6);

        GridLayout grid = new GridLayout(this);
        grid.setRowCount(3);
        grid.setColumnCount(3);
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1f));

        for (int i = 0; i < 9; i++) {
            final int slot = i;
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setFocusable(true);
            cell.setBackgroundResource(R.drawable.focus_bg);
            cell.setPadding(4, 4, 4, 4);
            cell.setOnClickListener(v -> launchSlot(slot));
            cell.setOnLongClickListener(v -> {
                pickUp(slot);
                return true;
            });

            ImageView iv = new ImageView(this);
            cell.addView(iv, new LinearLayout.LayoutParams(dp(52), dp(52)));

            TextView tv = text("", Color.WHITE, 13, Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            cell.addView(tv, new LinearLayout.LayoutParams(-1, -2));

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = 0;
            lp.rowSpec = GridLayout.spec(i / 3, 1f);
            lp.columnSpec = GridLayout.spec(i % 3, 1f);
            lp.setMargins(3, 3, 3, 3);
            grid.addView(cell, lp);

            slots[i] = cell;
            icons[i] = iv;
            labels[i] = tv;
        }

        pageText = text("", Color.LTGRAY, 12, Gravity.CENTER);
        pageText.setPadding(0, 2, 0, 4);
        root.addView(pageText, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout softBar = new LinearLayout(this);
        softBar.setBackgroundColor(Color.parseColor("#1E1E1E"));
        softBar.setPadding(6, 4, 6, 4);
        int cyan = Color.parseColor("#66CCFF");
        TextView softLeft = text("◀ Prev", cyan, 12, Gravity.START);
        softLeft.setOnClickListener(v -> turnPage(-1));
        softCenter = text("SELECT", Color.WHITE, 12, Gravity.CENTER);
        TextView softRight = text("Next ▶", cyan, 12, Gravity.END);
        softRight.setOnClickListener(v -> turnPage(1));
        for (TextView t : new TextView[]{softLeft, softCenter, softRight}) {
            softBar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        root.addView(softBar, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
        reloadApps();
        render();
        slots[0].requestFocus();
    }

    private TextView text(String s, int color, int sp, int gravity) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(sp);
        t.setGravity(gravity);
        return t;
    }

    // ---------- Lifecycle ----------
    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (panel != null) panel.dismiss();
        held = null;
        page = 0;
        refresh();
        slots[0].requestFocus();
    }

    private void refresh() {
        reloadApps();
        page = Math.min(page, totalPages() - 1);
        render();
    }

    // ---------- Apps and Home slots ----------
    private SharedPreferences prefs() {
        return getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
    }

    private String componentKey(ResolveInfo ri) {
        return ri.activityInfo.packageName + "/" + ri.activityInfo.name;
    }

    // Comma-separated; an empty entry is an empty Home slot
    private List<String> loadSlots() {
        String raw = prefs().getString(SettingsActivity.KEY_PINNED, "");
        if (raw.isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(raw.split(",", -1)));
    }

    private void saveSlots(List<String> keys) {
        while (!keys.isEmpty() && keys.get(keys.size() - 1).isEmpty()) {
            keys.remove(keys.size() - 1);
        }
        prefs().edit().putString(SettingsActivity.KEY_PINNED, TextUtils.join(",", keys)).apply();
    }

    private void reloadApps() {
        List<String> pinned = loadSlots();
        Set<String> hidden = prefs()
                .getStringSet(SettingsActivity.KEY_HIDDEN, new HashSet<String>());
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Map<String, ResolveInfo> byKey = new HashMap<>();
        List<ResolveInfo> unpinned = new ArrayList<>();

        for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
            if (getPackageName().equals(ri.activityInfo.packageName)) continue;
            String key = componentKey(ri);
            if (hidden.contains(key)) continue;
            byKey.put(key, ri);
            if (!pinned.contains(key)) unpinned.add(ri);
        }
        Collections.sort(unpinned, (a, c) -> a.loadLabel(pm).toString()
                .compareToIgnoreCase(c.loadLabel(pm).toString()));

        // While moving, always keep at least one free Home slot
        homeSize = held != null
                ? (pinned.size() / 9 + 1) * 9
                : (pinned.size() + 8) / 9 * 9;
        apps.clear();
        for (int i = 0; i < homeSize; i++) {
            apps.add(i < pinned.size() ? byKey.get(pinned.get(i)) : null);
        }
        apps.addAll(unpinned);
    }

    // ---------- Moving apps (hold OK) ----------
    private void pickUp(int slot) {
        int idx = page * 9 + slot;
        if (held != null || idx >= apps.size() || apps.get(idx) == null) return;
        held = apps.get(idx);
        boolean isPinned = loadSlots().contains(componentKey(held));
        reloadApps();
        if (!isPinned) page = 0;
        render();
        slots[slot].requestFocus();
    }

    private void drop(int slot) {
        String key = componentKey(held);
        List<String> keys = loadSlots();
        int from = keys.indexOf(key);
        int to = page * 9 + slot;
        if (to < homeSize) {
            while (keys.size() <= to) keys.add("");
            if (from >= 0) keys.set(from, keys.get(to));
            keys.set(to, key);
        } else if (from >= 0) {
            keys.set(from, "");
        }
        held = null;
        saveSlots(keys);
        refresh();
        slots[slot].requestFocus();
    }

    // ---------- Helpers ----------
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int totalPages() {
        return Math.max(1, (apps.size() + 8) / 9);
    }

    private void turnPage(int step) {
        page = (page + step + totalPages()) % totalPages();
        render();
    }

    private int getFocusedSlot() {
        View focused = getCurrentFocus();
        for (int i = 0; i < 9; i++) {
            if (slots[i] == focused) return i;
        }
        return -1;
    }

    // ---------- Draw screen ----------
    private void render() {
        SharedPreferences prefs = prefs();
        int iconPx = dp(prefs.getInt(SettingsActivity.KEY_ICON_SIZE, 52));
        int labelSp = prefs.getInt(SettingsActivity.KEY_LABEL_SIZE, 13);
        boolean showNumbers = prefs.getBoolean(SettingsActivity.KEY_SHOW_NUMBERS, true);
        boolean showPageBar = prefs.getBoolean(SettingsActivity.KEY_SHOW_PAGE_BAR, true);

        if (prefs.getBoolean(SettingsActivity.KEY_WALLPAPER, false)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            root.setBackgroundColor(Color.parseColor("#88000000"));
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            root.setBackgroundColor(Color.BLACK);
        }

        PackageManager pm = getPackageManager();
        for (int i = 0; i < 9; i++) {
            icons[i].getLayoutParams().width = iconPx;
            icons[i].getLayoutParams().height = iconPx;
            icons[i].requestLayout();
            labels[i].setVisibility(labelSp == 0 ? View.GONE : View.VISIBLE);
            if (labelSp != 0) labels[i].setTextSize(labelSp);

            int idx = page * 9 + i;
            ResolveInfo ri = idx < apps.size() ? apps.get(idx) : null;
            if (ri != null) {
                icons[i].setImageDrawable(ri.loadIcon(pm));
                String prefix = showNumbers ? (i + 1) + ". " : "";
                labels[i].setText(prefix + ri.loadLabel(pm));
            } else {
                icons[i].setImageDrawable(null);
                labels[i].setText("");
            }
        }

        boolean home = page * 9 < homeSize;
        pageText.setVisibility(showPageBar || held != null ? View.VISIBLE : View.GONE);
        softCenter.setText(held != null ? "DROP" : "SELECT");
        pageText.setTextColor(Color.parseColor(home ? "#66CCFF" : "#CCCCCC"));
        pageText.setCompoundDrawablesWithIntrinsicBounds(
                home ? R.drawable.ic_home : 0, 0, 0, 0);
        pageText.setCompoundDrawablePadding(dp(4));
        String where = (home ? "Home " : "Apps ") + (page + 1) + "/" + totalPages();
        pageText.setText(held != null
                ? "Moving " + held.loadLabel(pm) + " · " + where
                : where + "  [0:Set]");
    }

    // ---------- Launch ----------
    private void launchSlot(int slot) {
        if (held != null) {
            drop(slot);
            return;
        }
        int idx = page * 9 + slot;
        if (idx >= apps.size() || apps.get(idx) == null) return;
        ResolveInfo ri = apps.get(idx);
        startActivity(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(ri.activityInfo.packageName, ri.activityInfo.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    // ---------- Keys ----------
    // Launch on release, so the opened app never sees the number
    private boolean handleNumberKey(KeyEvent e) {
        int code = e.getKeyCode();
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            pressedKey = code;
        } else if (e.getAction() == KeyEvent.ACTION_UP && code == pressedKey) {
            pressedKey = -1;
            launchSlot(code >= KeyEvent.KEYCODE_NUMPAD_1
                    ? code - KeyEvent.KEYCODE_NUMPAD_1
                    : code - KeyEvent.KEYCODE_1);
        }
        return true;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();

        // Home screen never closes on Back; it only cancels a move
        if (code == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP && held != null) {
                held = null;
                refresh();
            }
            return true;
        }
        if ((code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_9)
                || (code >= KeyEvent.KEYCODE_NUMPAD_1 && code <= KeyEvent.KEYCODE_NUMPAD_9)) {
            return handleNumberKey(e);
        }
        if (e.getAction() != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(e);
        int focused = getFocusedSlot();

        // Up on the top row opens the panel
        if (code == KeyEvent.KEYCODE_DPAD_UP && held == null
                && focused >= 0 && focused < 3) {
            if (e.getRepeatCount() == 0) {
                panel = new QuickPanel(this);
                panel.show();
            }
            return true;
        }

        boolean left = code == KeyEvent.KEYCODE_DPAD_LEFT && focused != -1 && focused % 3 == 0;
        boolean right = code == KeyEvent.KEYCODE_DPAD_RIGHT && focused % 3 == 2;
        if (left || right) {
            int edgeMode = prefs().getInt(SettingsActivity.KEY_EDGE_MODE, 0);
            if (edgeMode == 0) {
                turnPage(left ? -1 : 1);
                slots[left ? focused + 2 : focused - 2].requestFocus();
            } else if (edgeMode == 1) {
                slots[(focused + (left ? 8 : 1)) % 9].requestFocus();
            }
            return true;
        }
        if (code == KeyEvent.KEYCODE_STAR || code == KeyEvent.KEYCODE_SOFT_LEFT) {
            turnPage(-1);
            return true;
        }
        if (code == KeyEvent.KEYCODE_POUND || code == KeyEvent.KEYCODE_SOFT_RIGHT) {
            turnPage(1);
            return true;
        }
        if (code == KeyEvent.KEYCODE_0 || code == KeyEvent.KEYCODE_NUMPAD_0
                || code == KeyEvent.KEYCODE_MENU) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
}