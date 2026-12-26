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
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {

    // =========================================================================
    // 1. VARIABLES & UI REFERENCES
    // =========================================================================
    private final List<ResolveInfo> apps = new ArrayList<>();
    private final LinearLayout[] slots = new LinearLayout[9];
    private final ImageView[] icons = new ImageView[9];
    private final TextView[] labels = new TextView[9];
    private LinearLayout root;
    private TextView pageText;
    private TextView softLeft;
    private TextView softCenter;
    private TextView softRight;
    private int page = 0;
    private int pinnedCount = 0;

    // =========================================================================
    // 2. SCREEN SETUP (Runs once when the launcher starts)
    // =========================================================================
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        // Main screen container
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(6, 6, 6, 6);

        // 3x3 App Grid
        GridLayout grid = new GridLayout(this);
        grid.setRowCount(3);
        grid.setColumnCount(3);
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Build all 9 clickable/focusable slots
        for (int i = 0; i < 9; i++) {
            final int slot = i;
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setFocusable(true);
            cell.setBackgroundResource(R.drawable.focus_bg);
            cell.setPadding(4, 4, 4, 4);
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    launchSlot(slot);
                }
            });

            // App Icon
            ImageView iv = new ImageView(this);
            cell.addView(iv, new LinearLayout.LayoutParams(dp(52), dp(52)));

            // App Name Label
            TextView tv = new TextView(this);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(13);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setGravity(Gravity.CENTER);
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

        // Compact Home / Page Indicator right above the Softkey Bar
        pageText = new TextView(this);
        pageText.setTextColor(Color.LTGRAY);
        pageText.setTextSize(12);
        pageText.setGravity(Gravity.CENTER);
        pageText.setPadding(0, 2, 0, 4);
        root.addView(pageText, new LinearLayout.LayoutParams(-2, -2));

        // 3-Slot Softkey Bar (Left: Prev | Center: SELECT | Right: Next)
        LinearLayout softBar = new LinearLayout(this);
        softBar.setOrientation(LinearLayout.HORIZONTAL);
        softBar.setBackgroundColor(Color.parseColor("#1E1E1E"));
        softBar.setPadding(6, 4, 6, 4);

        softLeft = new TextView(this);
        softLeft.setText("◀ Prev");
        softLeft.setTextColor(Color.parseColor("#66CCFF"));
        softLeft.setTextSize(12);
        softLeft.setGravity(Gravity.START);
        softLeft.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                page = (page - 1 + totalPages()) % totalPages();
                render();
            }
        });
        softBar.addView(softLeft, new LinearLayout.LayoutParams(0, -2, 1f));

        softCenter = new TextView(this);
        softCenter.setText("SELECT");
        softCenter.setTextColor(Color.WHITE);
        softCenter.setTextSize(12);
        softCenter.setGravity(Gravity.CENTER);
        softBar.addView(softCenter, new LinearLayout.LayoutParams(0, -2, 1f));

        softRight = new TextView(this);
        softRight.setText("Next ▶");
        softRight.setTextColor(Color.parseColor("#66CCFF"));
        softRight.setTextSize(12);
        softRight.setGravity(Gravity.END);
        softRight.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                page = (page + 1) % totalPages();
                render();
            }
        });
        softBar.addView(softRight, new LinearLayout.LayoutParams(0, -2, 1f));

        root.addView(softBar, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
        reloadApps();
        render();
        slots[0].requestFocus();
    }

    // =========================================================================
    // 3. LIFECYCLE (Returning from Settings or pressing hardware Home key)
    // =========================================================================
    @Override
    protected void onResume() {
        super.onResume();
        reloadApps();
        if (page >= totalPages()) page = totalPages() - 1;
        render();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        page = 0;
        render();
        slots[0].requestFocus();
    }
    // =========================================================================
    // 4. LOAD, PIN, HIDE & SORT APPS
    // =========================================================================
    private String componentKey(ResolveInfo ri) {
        return ri.activityInfo.packageName + "/" + ri.activityInfo.name;
    }

    private void reloadApps() {
        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
        List<String> pinned = new ArrayList<>();
        String rawPinned = prefs.getString(SettingsActivity.KEY_PINNED, "");
        if (!rawPinned.isEmpty()) {
            for (String s : rawPinned.split(",")) {
                if (!s.trim().isEmpty()) pinned.add(s.trim());
            }
        }
        Set<String> hidden = prefs.getStringSet(SettingsActivity.KEY_HIDDEN, new HashSet<String>());

        final PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Map<String, ResolveInfo> byKey = new HashMap<>();
        List<ResolveInfo> unpinned = new ArrayList<>();

        for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
            if (getPackageName().equals(ri.activityInfo.packageName)) continue;
            String key = componentKey(ri);
            if (hidden != null && hidden.contains(key)) continue;
            byKey.put(key, ri);
            if (!pinned.contains(key)) {
                unpinned.add(ri);
            }
        }

        Collections.sort(unpinned, new Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo a, ResolveInfo c) {
                return a.loadLabel(pm).toString().compareToIgnoreCase(c.loadLabel(pm).toString());
            }
        });

        apps.clear();
        for (String key : pinned) {
            ResolveInfo ri = byKey.get(key);
            if (ri != null) apps.add(ri);
        }
        pinnedCount = apps.size();

        // Pad Page 1 to 9 slots so Page 2 starts the unpinned apps cleanly
        if (pinnedCount > 0 && pinnedCount < 9) {
            while (apps.size() < 9) {
                apps.add(null);
            }
        }
        apps.addAll(unpinned);
    }

    // =========================================================================
    // 5. HELPER METHODS (Screen sizing, page count, current D-pad focus)
    // =========================================================================
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int totalPages() {
        return Math.max(1, (apps.size() + 8) / 9);
    }

    private int getFocusedSlot() {
        View focused = getCurrentFocus();
        for (int i = 0; i < 9; i++) {
            if (slots[i] == focused) return i;
        }
        return -1;
    }

    // =========================================================================
    // 6. DRAW SCREEN (Applies settings, icons, labels & Home house icon)
    // =========================================================================
    private void render() {
        SharedPreferences prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE);
        int iconPx = dp(prefs.getInt(SettingsActivity.KEY_ICON_SIZE, 52));
        int labelSp = prefs.getInt(SettingsActivity.KEY_LABEL_SIZE, 13);
        boolean showNumbers = prefs.getBoolean(SettingsActivity.KEY_SHOW_NUMBERS, true);
        boolean showPageBar = prefs.getBoolean(SettingsActivity.KEY_SHOW_PAGE_BAR, true);
        boolean showWallpaper = prefs.getBoolean(SettingsActivity.KEY_WALLPAPER, false);

        // Background mode (Pure Black vs System Wallpaper)
        if (showWallpaper) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            root.setBackgroundColor(Color.parseColor("#88000000"));
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            root.setBackgroundColor(Color.BLACK);
        }

        // Update all 9 grid slots
        PackageManager pm = getPackageManager();
        int start = page * 9;
        for (int i = 0; i < 9; i++) {
            icons[i].getLayoutParams().width = iconPx;
            icons[i].getLayoutParams().height = iconPx;
            icons[i].requestLayout();

            if (labelSp == 0) {
                labels[i].setVisibility(View.GONE);
            } else {
                labels[i].setVisibility(View.VISIBLE);
                labels[i].setTextSize(labelSp);
            }

            int idx = start + i;
            ResolveInfo ri = (idx < apps.size()) ? apps.get(idx) : null;
            if (ri != null) {
                icons[i].setImageDrawable(ri.loadIcon(pm));
                String prefix = showNumbers ? (i + 1) + ". " : "";
                labels[i].setText(prefix + ri.loadLabel(pm));
            } else {
                icons[i].setImageDrawable(null);
                labels[i].setText("");
            }
        }

        // Bottom Page Indicator & Home Vector Icon (ic_home)
        pageText.setVisibility(showPageBar ? View.VISIBLE : View.GONE);
        if (pinnedCount > 0 && page == 0) {
            pageText.setTextColor(Color.parseColor("#66CCFF"));
            pageText.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_home, 0, 0, 0);
            pageText.setCompoundDrawablePadding(dp(4));
            pageText.setText("Home 1/" + totalPages() + "  [0:Set]");
        } else {
            pageText.setTextColor(Color.LTGRAY);
            pageText.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
            pageText.setText("Apps " + (page + 1) + "/" + totalPages() + "  [0:Set]");
        }
    }

    // =========================================================================
    // 7. LAUNCH SELECTED APP
    // =========================================================================
    private void launchSlot(int slot) {
        int idx = page * 9 + slot;
        if (idx >= apps.size()) return;
        ResolveInfo ri = apps.get(idx);
        if (ri == null) return;
        Intent i = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(ri.activityInfo.packageName, ri.activityInfo.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    // =========================================================================
    // 8. KEYPAD & D-PAD CONTROLS (D-pad edges, *, #, 0, and 1-9)
    // =========================================================================
    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            int code = e.getKeyCode();
            int focused = getFocusedSlot();
            int edgeMode = getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE)
                    .getInt(SettingsActivity.KEY_EDGE_MODE, 0);

            // D-pad Left at left edge
            if (code == KeyEvent.KEYCODE_DPAD_LEFT && focused != -1 && focused % 3 == 0) {
                if (edgeMode == 0) {
                    page = (page - 1 + totalPages()) % totalPages();
                    render();
                    slots[focused + 2].requestFocus();
                } else if (edgeMode == 1) {
                    slots[(focused + 8) % 9].requestFocus();
                }
                return true;
            }
            // D-pad Right at right edge
            if (code == KeyEvent.KEYCODE_DPAD_RIGHT && focused != -1 && focused % 3 == 2) {
                if (edgeMode == 0) {
                    page = (page + 1) % totalPages();
                    render();
                    slots[focused - 2].requestFocus();
                } else if (edgeMode == 1) {
                    slots[(focused + 1) % 9].requestFocus();
                }
                return true;
            }
            // * or Left Softkey = Previous Page
            if (code == KeyEvent.KEYCODE_STAR || code == KeyEvent.KEYCODE_SOFT_LEFT) {
                page = (page - 1 + totalPages()) % totalPages();
                render();
                return true;
            }
            // # or Right Softkey = Next Page
            if (code == KeyEvent.KEYCODE_POUND || code == KeyEvent.KEYCODE_SOFT_RIGHT) {
                page = (page + 1) % totalPages();
                render();
                return true;
            }
            // 0 or Menu Key = Open SettingsActivity
            if (code == KeyEvent.KEYCODE_0 || code == KeyEvent.KEYCODE_NUMPAD_0 || code == KeyEvent.KEYCODE_MENU) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            // 1-9 = Direct Slot Launch
            if (code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_9) {
                launchSlot(code - KeyEvent.KEYCODE_1);
                return true;
            }
            if (code >= KeyEvent.KEYCODE_NUMPAD_1 && code <= KeyEvent.KEYCODE_NUMPAD_9) {
                launchSlot(code - KeyEvent.KEYCODE_NUMPAD_1);
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }
}
