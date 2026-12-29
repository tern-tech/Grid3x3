package io.github.tern_tech.grid3x3;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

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
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(8, 8, 8, 8);

        TextView header = text("Grid3x3 Settings", Color.parseColor("#66CCFF"), 16);
        header.setPadding(4, 4, 4, 8);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView footer = text("1-9 / OK: Select   Back: Save", Color.LTGRAY, 12);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 6, 0, 0);
        root.addView(footer);

        setContentView(root);
        buildMenu();
    }

    private void buildMenu() {
        int focused = Math.max(0, list.indexOfChild(list.getFocusedChild()));
        list.removeAllViews();

        int pinned = 0;
        for (String s : prefs.getString(KEY_PINNED, "").split(",")) {
            if (!s.isEmpty()) pinned++;
        }

        row("1. Pinned Apps", pinned + " pinned", () -> Toast.makeText(this,
                "Hold OK on an app to move it", Toast.LENGTH_LONG).show());
        row("2. Hidden Apps", getHiddenSet().size() + " hidden", this::openHideManager);
        intRow("3. Icon Size", KEY_ICON_SIZE, 52,
                new int[]{42, 48, 52, 58},
                new String[]{"42 dp", "48 dp", "52 dp", "58 dp"});
        intRow("4. Label Size", KEY_LABEL_SIZE, 13,
                new int[]{11, 13, 15, 0},
                new String[]{"11 sp", "13 sp", "15 sp", "OFF"});
        boolRow("5. Slot Numbers", KEY_SHOW_NUMBERS, true, "ON", "OFF");
        intRow("6. Edge Wrap", KEY_EDGE_MODE, 0,
                new int[]{0, 1, 2},
                new String[]{"Wrap Pages", "Wrap Rows", "Stop"});
        boolRow("7. Page Bar", KEY_SHOW_PAGE_BAR, true, "ON", "OFF");
        boolRow("8. Background", KEY_WALLPAPER, false, "Wallpaper", "Pure Black");
        row("9. Reset Defaults", "Reset", () -> {
            prefs.edit().clear().apply();
            Toast.makeText(this, "Defaults restored", Toast.LENGTH_SHORT).show();
            buildMenu();
        });

        list.getChildAt(Math.min(focused, list.getChildCount() - 1)).requestFocus();
    }

    // ---------- Rows and pick-lists ----------
    private void intRow(String title, String key, int def, int[] values, String[] names) {
        int now = 0;
        int saved = prefs.getInt(key, def);
        for (int i = 0; i < values.length; i++) {
            if (values[i] == saved) now = i;
        }
        final int current = now;
        row(title, names[current], () -> choose(title, names, current,
                i -> prefs.edit().putInt(key, values[i]).apply()));
    }

    private void boolRow(String title, String key, boolean def, String on, String off) {
        int current = prefs.getBoolean(key, def) ? 0 : 1;
        String[] names = {on, off};
        row(title, names[current], () -> choose(title, names, current,
                i -> prefs.edit().putBoolean(key, i == 0).apply()));
    }

    private void choose(String title, String[] names, int current, IntConsumer save) {
        new AlertDialog.Builder(this)
                .setTitle(title.substring(3))
                .setSingleChoiceItems(names, current, (d, i) -> {
                    save.accept(i);
                    d.dismiss();
                    buildMenu();
                })
                .show();
    }

    private TextView text(String s, int color, int sp) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(sp);
        return t;
    }

    private void row(String title, String value, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setFocusable(true);
        row.setBackgroundResource(R.drawable.focus_bg);
        row.setPadding(10, 10, 10, 10);
        row.addView(text(title, Color.WHITE, 14), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(text(value, Color.parseColor("#66CCFF"), 13));
        row.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 3, 0, 3);
        list.addView(row, lp);
    }

    // ---------- Hidden apps ----------
    private Set<String> getHiddenSet() {
        return new HashSet<>(prefs.getStringSet(KEY_HIDDEN, new HashSet<String>()));
    }

    private String key(ResolveInfo ri) {
        return ri.activityInfo.packageName + "/" + ri.activityInfo.name;
    }

    private void openHideManager() {
        PackageManager pm = getPackageManager();
        Set<String> hidden = getHiddenSet();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> all = new ArrayList<>();
        for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
            if (!getPackageName().equals(ri.activityInfo.packageName)) all.add(ri);
        }
        // Alphabetical, with hidden apps first
        Collections.sort(all, (a, b) -> a.loadLabel(pm).toString()
                .compareToIgnoreCase(b.loadLabel(pm).toString()));
        Collections.sort(all, (a, b) ->
                Boolean.compare(hidden.contains(key(b)), hidden.contains(key(a))));

        String[] names = new String[all.size()];
        boolean[] checked = new boolean[all.size()];
        for (int i = 0; i < all.size(); i++) {
            names[i] = all.get(i).loadLabel(pm).toString();
            checked[i] = hidden.contains(key(all.get(i)));
        }
        new AlertDialog.Builder(this)
                .setTitle("Check Apps to Hide")
                .setMultiChoiceItems(names, checked, (d, i, isChecked) -> {
                    if (isChecked) hidden.add(key(all.get(i)));
                    else hidden.remove(key(all.get(i)));
                    prefs.edit().putStringSet(KEY_HIDDEN, new HashSet<>(hidden)).apply();
                    buildMenu();
                })
                .setPositiveButton("Done", null)
                .show();
    }

    // ---------- Keys ----------
    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int n = e.getKeyCode() - KeyEvent.KEYCODE_1;
        if (n >= 0 && n < list.getChildCount()) {
            if (e.getAction() == KeyEvent.ACTION_UP) {
                list.getChildAt(n).requestFocus();
                list.getChildAt(n).performClick();
            }
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
}