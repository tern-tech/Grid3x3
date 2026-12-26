package io.github.tern_tech.grid3x3;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SettingsActivity extends Activity {
    public static final String PREFS_NAME = "grid3x3_prefs";
    public static final String KEY_PINNED = "pinned_order";
    public static final String KEY_HIDDEN = "hidden_apps";
    public static final String KEY_ICON_SIZE = "icon_size_dp";
    public static final String KEY_LABEL_SIZE = "label_size_sp";
    public static final String KEY_SHOW_NUMBERS = "show_numbers";
    public static final String KEY_EDGE_MODE = "edge_mode";
    public static final String KEY_SHOW_PAGE_BAR = "show_page_bar";
    public static final String KEY_WALLPAPER = "show_wallpaper";

    private SharedPreferences prefs;
    private LinearLayout listContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(8, 8, 8, 8);

        TextView header = new TextView(this);
        header.setText("Grid3x3 Settings");
        header.setTextColor(Color.parseColor("#66CCFF"));
        header.setTextSize(16);
        header.setPadding(4, 4, 4, 8);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView footer = new TextView(this);
        footer.setText("1-9 / OK: Select   Back: Save");
        footer.setTextColor(Color.LTGRAY);
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 6, 0, 0);
        root.addView(footer);

        setContentView(root);
        buildMenu();
    }

    private void buildMenu() {
        int focusedIndex = getFocusedIndex();
        listContainer.removeAllViews();

        List<String> pinned = getPinnedList();
        Set<String> hidden = getHiddenSet();

        addSettingRow("1. Pinned Apps", pinned.size() + " pinned", new Runnable() {
            @Override
            public void run() {
                openPinManager();
            }
        });

        addSettingRow("2. Hidden Apps", hidden.size() + " hidden", new Runnable() {
            @Override
            public void run() {
                openHideManager();
            }
        });

        final int iconSize = prefs.getInt(KEY_ICON_SIZE, 52);
        addSettingRow("3. Icon Size", iconSize + " dp", new Runnable() {
            @Override
            public void run() {
                int next = (iconSize == 42) ? 48 : (iconSize == 48) ? 52 : (iconSize == 52) ? 58 : 42;
                prefs.edit().putInt(KEY_ICON_SIZE, next).apply();
                buildMenu();
            }
        });

        final int labelSize = prefs.getInt(KEY_LABEL_SIZE, 13);
        String labelVal = (labelSize == 0) ? "OFF" : labelSize + " sp";
        addSettingRow("4. Label Size", labelVal, new Runnable() {
            @Override
            public void run() {
                int next = (labelSize == 13) ? 15 : (labelSize == 15) ? 0 : (labelSize == 0) ? 11 : 13;
                prefs.edit().putInt(KEY_LABEL_SIZE, next).apply();
                buildMenu();
            }
        });

        final boolean showNums = prefs.getBoolean(KEY_SHOW_NUMBERS, true);
        addSettingRow("5. Slot Numbers", showNums ? "ON" : "OFF", new Runnable() {
            @Override
            public void run() {
                prefs.edit().putBoolean(KEY_SHOW_NUMBERS, !showNums).apply();
                buildMenu();
            }
        });

        final int edgeMode = prefs.getInt(KEY_EDGE_MODE, 0);
        String edgeVal = (edgeMode == 0) ? "Wrap Pages" : (edgeMode == 1) ? "Wrap Rows" : "Stop";
        addSettingRow("6. Edge Wrap", edgeVal, new Runnable() {
            @Override
            public void run() {
                int next = (edgeMode + 1) % 3;
                prefs.edit().putInt(KEY_EDGE_MODE, next).apply();
                buildMenu();
            }
        });

        final boolean showBar = prefs.getBoolean(KEY_SHOW_PAGE_BAR, true);
        addSettingRow("7. Page Bar", showBar ? "ON" : "OFF", new Runnable() {
            @Override
            public void run() {
                prefs.edit().putBoolean(KEY_SHOW_PAGE_BAR, !showBar).apply();
                buildMenu();
            }
        });

        final boolean wallpaper = prefs.getBoolean(KEY_WALLPAPER, false);
        addSettingRow("8. Background", wallpaper ? "Wallpaper" : "Pure Black", new Runnable() {
            @Override
            public void run() {
                prefs.edit().putBoolean(KEY_WALLPAPER, !wallpaper).apply();
                buildMenu();
            }
        });

        addSettingRow("9. Reset Defaults", "Reset", new Runnable() {
            @Override
            public void run() {
                prefs.edit().clear().apply();
                Toast.makeText(SettingsActivity.this, "Defaults restored", Toast.LENGTH_SHORT).show();
                buildMenu();
            }
        });

        if (listContainer.getChildCount() > 0) {
            int target = Math.min(Math.max(0, focusedIndex), listContainer.getChildCount() - 1);
            listContainer.getChildAt(target).requestFocus();
        }
    }
    private void addSettingRow(String title, String value, final Runnable onSelect) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setFocusable(true);
        row.setBackgroundResource(R.drawable.focus_bg);
        row.setPadding(10, 10, 10, 10);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(14);
        row.addView(tvTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView tvValue = new TextView(this);
        tvValue.setText(value);
        tvValue.setTextColor(Color.parseColor("#66CCFF"));
        tvValue.setTextSize(13);
        row.addView(tvValue);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onSelect.run();
            }
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 3, 0, 3);
        listContainer.addView(row, lp);
    }

    private List<ResolveInfo> getAllLaunchableApps() {
        final PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = new ArrayList<>();
        for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
            if (!getPackageName().equals(ri.activityInfo.packageName)) {
                list.add(ri);
            }
        }
        Collections.sort(list, new Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo a, ResolveInfo c) {
                return a.loadLabel(pm).toString().compareToIgnoreCase(c.loadLabel(pm).toString());
            }
        });
        return list;
    }

    private String componentKey(ResolveInfo ri) {
        return ri.activityInfo.packageName + "/" + ri.activityInfo.name;
    }

    private List<String> getPinnedList() {
        List<String> list = new ArrayList<>();
        String raw = prefs.getString(KEY_PINNED, "");
        if (!raw.isEmpty()) {
            for (String s : raw.split(",")) {
                if (!s.trim().isEmpty()) list.add(s.trim());
            }
        }
        return list;
    }

    private void savePinnedList(List<String> list) {
        prefs.edit().putString(KEY_PINNED, TextUtils.join(",", list)).apply();
    }

    private Set<String> getHiddenSet() {
        Set<String> saved = prefs.getStringSet(KEY_HIDDEN, null);
        return saved == null ? new HashSet<String>() : new HashSet<>(saved);
    }

    private void saveHiddenSet(Set<String> set) {
        prefs.edit().putStringSet(KEY_HIDDEN, new HashSet<>(set)).apply();
    }

    private void openPinManager() {
        final PackageManager pm = getPackageManager();
        List<ResolveInfo> all = getAllLaunchableApps();
        final List<String> pinned = getPinnedList();

        Map<String, ResolveInfo> byKey = new HashMap<>();
        for (ResolveInfo ri : all) byKey.put(componentKey(ri), ri);

        final List<String> orderedKeys = new ArrayList<>();
        List<String> displayItems = new ArrayList<>();

        for (int i = 0; i < pinned.size(); i++) {
            String k = pinned.get(i);
            ResolveInfo ri = byKey.get(k);
            if (ri != null) {
                orderedKeys.add(k);
                displayItems.add("[#" + (i + 1) + "] " + ri.loadLabel(pm));
            }
        }
        for (ResolveInfo ri : all) {
            String k = componentKey(ri);
            if (!pinned.contains(k)) {
                orderedKeys.add(k);
                displayItems.add(ri.loadLabel(pm).toString());
            }
        }

        final String[] items = displayItems.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Pin / Reorder Apps")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        final String chosenKey = orderedKeys.get(which);
                        if (!pinned.contains(chosenKey)) {
                            pinned.add(chosenKey);
                            savePinnedList(pinned);
                            buildMenu();
                            openPinManager();
                        } else {
                            String[] actions = new String[]{"Move Earlier", "Move Later", "Unpin"};
                            new AlertDialog.Builder(SettingsActivity.this)
                                    .setTitle(items[which])
                                    .setItems(actions, new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int act) {
                                            int idx = pinned.indexOf(chosenKey);
                                            if (act == 0 && idx > 0) {
                                                Collections.swap(pinned, idx, idx - 1);
                                            } else if (act == 1 && idx >= 0 && idx < pinned.size() - 1) {
                                                Collections.swap(pinned, idx, idx + 1);
                                            } else if (act == 2) {
                                                pinned.remove(chosenKey);
                                            }
                                            savePinnedList(pinned);
                                            buildMenu();
                                            openPinManager();
                                        }
                                    })
                                    .show();
                        }
                    }
                })
                .setNegativeButton("Done", null)
                .show();
    }

    private void openHideManager() {
        final PackageManager pm = getPackageManager();
        final List<ResolveInfo> all = getAllLaunchableApps();
        final Set<String> hidden = getHiddenSet();

        String[] labels = new String[all.size()];
        boolean[] checked = new boolean[all.size()];
        for (int i = 0; i < all.size(); i++) {
            ResolveInfo ri = all.get(i);
            labels[i] = ri.loadLabel(pm).toString();
            checked[i] = hidden.contains(componentKey(ri));
        }

        new AlertDialog.Builder(this)
                .setTitle("Check Apps to Hide")
                .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which, boolean isChecked) {
                        String k = componentKey(all.get(which));
                        if (isChecked) {
                            hidden.add(k);
                        } else {
                            hidden.remove(k);
                        }
                        saveHiddenSet(hidden);
                        buildMenu();
                    }
                })
                .setPositiveButton("Done", null)
                .show();
    }

    private int getFocusedIndex() {
        View focused = getCurrentFocus();
        for (int i = 0; i < listContainer.getChildCount(); i++) {
            if (listContainer.getChildAt(i) == focused) return i;
        }
        return 0;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            int code = e.getKeyCode();
            int idx = -1;
            if (code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_9) {
                idx = code - KeyEvent.KEYCODE_1;
            } else if (code >= KeyEvent.KEYCODE_NUMPAD_1 && code <= KeyEvent.KEYCODE_NUMPAD_9) {
                idx = code - KeyEvent.KEYCODE_NUMPAD_1;
            }
            if (idx >= 0 && idx < listContainer.getChildCount()) {
                listContainer.getChildAt(idx).requestFocus();
                listContainer.getChildAt(idx).performClick();
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }
}
