package io.github.tern_tech.grid3x3;

import android.app.Dialog;
import android.app.Notification;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class QuickPanel extends Dialog {
    private static final int CYAN = Color.parseColor("#66CCFF");
    private static final int[] LEVELS = {20, 65, 125, 190, 255};
    private static final String[] NAMES = {"Very low", "Low", "Medium", "High", "Max"};

    private final Context ctx;
    private boolean quickPage = true;
    private boolean brightness = false;
    private LinearLayout root;
    private LinearLayout list;

    public QuickPanel(Context context) {
        super(context, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);
        ctx = context;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(8, 8, 8, 0);
        setContentView(root);

        // Stop short of the bottom so the home screen peeks through
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setGravity(Gravity.TOP);
        w.setLayout(-1, ctx.getResources().getDisplayMetrics().heightPixels - dp(48));

        setOnKeyListener((d, code, e) -> handleKey(code, e));
        setOnDismissListener(d -> NotificationService.onChange = null);
        NotificationService.onChange = () -> {
            if (!quickPage) build(focusedRow());
        };
        build(0);
    }

    // ---------- Drawing ----------
    private void build(int focus) {
        root.removeAllViews();
        String title = brightness ? "Brightness level"
                : quickPage ? "◀  Quick Settings  ▶" : "◀  Notifications  ▶";
        root.addView(label(title, CYAN, 15, Gravity.CENTER));

        list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        if (brightness) drawBrightness();
        else if (quickPage) drawQuick();
        else drawNotifications();

        View edge = new View(ctx);
        edge.setBackgroundColor(CYAN);
        root.addView(edge, new LinearLayout.LayoutParams(-1, dp(2)));

        if (!brightness && list.getChildCount() > 0) {
            list.getChildAt(Math.min(focus, list.getChildCount() - 1)).requestFocus();
        }
    }

    private void drawQuick() {
        WifiManager wifi = (WifiManager) ctx.getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
        PowerManager power = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
        boolean plane = Settings.Global.getInt(ctx.getContentResolver(),
                Settings.Global.AIRPLANE_MODE_ON, 0) == 1;

        row("1. Brightness:  " + NAMES[level()], () -> {
            if (Settings.System.canWrite(ctx)) {
                brightness = true;
                build(0);
            } else {
                open(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + ctx.getPackageName())));
            }
        });
        row("2. Wi-Fi  " + onOff(wifi.isWifiEnabled()), () -> toggleWifi(wifi));
        row("3. Airplane Mode  " + onOff(plane),
                () -> open(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)));
        row("4. Mobile Data", () -> open(new Intent().setClassName(
                "com.android.phone", "com.android.phone.MobileDataAccessSettings")));
        row("5. Bluetooth  " + onOff(bt != null && bt.isEnabled()), this::openBluetooth);
        row("6. Battery Saver  " + onOff(power.isPowerSaveMode()),
                () -> open(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)));
        row("7. All Settings", () -> {
            Intent i = ctx.getPackageManager()
                    .getLaunchIntentForPackage("jp.kyocera.settings.nfp");
            open(i != null ? i : new Intent(Settings.ACTION_SETTINGS));
        });
    }

    private void drawNotifications() {
        android.app.ActivityManager am =
                (android.app.ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        if (NotificationService.instance == null && am.isLowRamDevice()) {
            list.addView(label("⚠\nYour phone may not support this.\n\n"
                            + "Use your phone's own notification screen instead.",
                    Color.YELLOW, 14, Gravity.CENTER));
            return;
        }
        String enabled = Settings.Secure.getString(
                ctx.getContentResolver(), "enabled_notification_listeners");
        if (enabled == null || !enabled.contains(ctx.getPackageName() + "/")) {
            row("Turn on notification access", () ->
                    open(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
            return;
        }
        NotificationService service = NotificationService.instance;
        if (service == null) {
            list.addView(label("Connecting…", Color.LTGRAY, 14, Gravity.CENTER));
            return;
        }
        for (StatusBarNotification n : service.getActiveNotifications()) {
            Notification note = n.getNotification();
            CharSequence title = note.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence body = note.extras.getCharSequence(Notification.EXTRA_TEXT);
            if (title == null && body == null) continue;
            String text = (title == null ? "" : title.toString())
                    + (body == null ? "" : "\n" + body);
            row(text, () -> {
                try {
                    if (note.contentIntent == null) return;
                    note.contentIntent.send();
                    if ((note.flags & Notification.FLAG_AUTO_CANCEL) != 0) {
                        service.cancelNotification(n.getKey());
                    }
                    dismiss();
                } catch (Exception ex) {
                    toast("Could not open it");
                }
            });
        }
        if (list.getChildCount() == 0) {
            list.addView(label("No notifications", Color.LTGRAY, 14, Gravity.CENTER));
        } else {
            list.addView(label("0: Clear all", Color.LTGRAY, 12, Gravity.CENTER));
        }
    }

    private void drawBrightness() {
        int now = level();
        list.addView(label("▲\n" + NAMES[now], Color.WHITE, 16, Gravity.CENTER));
        for (int i = LEVELS.length - 1; i >= 0; i--) {
            View bar = new View(ctx);
            bar.setBackgroundColor(i <= now ? CYAN : Color.parseColor("#333333"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(90), dp(16));
            lp.gravity = Gravity.CENTER_HORIZONTAL;
            lp.setMargins(0, dp(3), 0, dp(3));
            list.addView(bar, lp);
        }
        list.addView(label("▼", Color.WHITE, 16, Gravity.CENTER));
    }

    private TextView label(String s, int color, int sp, int gravity) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(sp);
        t.setGravity(gravity);
        t.setPadding(4, 4, 4, 4);
        return t;
    }

    private void row(String s, Runnable action) {
        TextView t = label(s, Color.WHITE, 14, Gravity.START);
        t.setMaxLines(3);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setFocusable(true);
        t.setBackgroundResource(R.drawable.focus_bg);
        t.setPadding(10, 8, 10, 8);
        t.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 3, 0, 3);
        list.addView(t, lp);
    }

    // ---------- Keys ----------
    private boolean handleKey(int code, KeyEvent e) {
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        boolean up = e.getAction() == KeyEvent.ACTION_UP;

        if (brightness) {
            if (down && code == KeyEvent.KEYCODE_DPAD_UP) setLevel(level() + 1);
            if (down && code == KeyEvent.KEYCODE_DPAD_DOWN) setLevel(level() - 1);
            if (up && (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_DPAD_CENTER
                    || code == KeyEvent.KEYCODE_ENTER)) {
                brightness = false;
                build(0);
            }
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT
                || code == KeyEvent.KEYCODE_STAR || code == KeyEvent.KEYCODE_POUND
                || code == KeyEvent.KEYCODE_SOFT_LEFT || code == KeyEvent.KEYCODE_SOFT_RIGHT) {
            if (down && e.getRepeatCount() == 0) {
                quickPage = !quickPage;
                build(0);
            }
            return true;
        }
        if (code == KeyEvent.KEYCODE_0 && !quickPage) {
            if (up && NotificationService.instance != null) {
                NotificationService.instance.cancelAllNotifications();
            }
            return true;
        }
        if (code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_9) {
            int n = code - KeyEvent.KEYCODE_1;
            // Act on release so the next screen never sees the number
            if (up && n < list.getChildCount()) list.getChildAt(n).performClick();
            return true;
        }
        return false;
    }

    // ---------- Actions ----------
    private int level() {
        int value = Settings.System.getInt(ctx.getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS, 125);
        int best = 0;
        for (int i = 1; i < LEVELS.length; i++) {
            if (Math.abs(LEVELS[i] - value) < Math.abs(LEVELS[best] - value)) best = i;
        }
        return best;
    }

    private void setLevel(int i) {
        i = Math.max(0, Math.min(LEVELS.length - 1, i));
        Settings.System.putInt(ctx.getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        Settings.System.putInt(ctx.getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS, LEVELS[i]);
        build(0);
    }
    @SuppressWarnings("deprecation")
    private void toggleWifi(WifiManager wifi) {
        if (!wifi.setWifiEnabled(!wifi.isWifiEnabled())) {
            open(new Intent(Settings.ACTION_WIFI_SETTINGS));
            return;
        }
        toast("Switching Wi-Fi…");
        root.postDelayed(() -> {
            if (quickPage && !brightness) build(1);
        }, 3000);
    }
    private void openBluetooth() {
        Intent i = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);
        android.content.pm.PackageManager pm = ctx.getPackageManager();
        for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(i, 0)) {
            if ("Bluetooth".contentEquals(ri.loadLabel(pm))) {
                i.setClassName(ri.activityInfo.packageName, ri.activityInfo.name);
            }
        }
        open(i);
    }


    private void open(Intent i) {
        try {
            ctx.startActivity(i);
            dismiss();
        } catch (Exception ex) {
            toast("Not available on this phone");
        }
    }

    private void toast(String s) {
        Toast.makeText(ctx, s, Toast.LENGTH_SHORT).show();
    }

    private String onOff(boolean on) {
        return on ? "[On]" : "[Off]";
    }

    private int focusedRow() {
        return Math.max(0, list.indexOfChild(list.getFocusedChild()));
    }

    private int dp(int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}