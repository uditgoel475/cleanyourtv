package com.gathin.tvhome;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashSet;
import java.util.Set;

/**
 * The panel the remote's Settings button opens when {@code settings_key_panel} is on (HomeKeyService):
 * a few glass rows under the Settings pill, over Home or whatever app is playing. Translucent and in a
 * task of its own, so the app behind keeps running and Back returns to it. Pressing Settings again
 * closes the panel.
 */
public final class QuickSettingsActivity extends Activity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    private static final String PLAY_STORE = "com.android.vending";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_quick_settings);
        if (getResources().getBoolean(R.bool.rtl_menu_bar)) {
            View panel = findViewById(R.id.panel);
            android.widget.FrameLayout.LayoutParams position =
                    (android.widget.FrameLayout.LayoutParams) panel.getLayoutParams();
            position.gravity = android.view.Gravity.TOP | android.view.Gravity.LEFT;
            int inset = position.getMarginEnd();
            position.setMarginEnd(0);
            position.setMargins(inset, position.topMargin, 0, position.bottomMargin);
            panel.setLayoutParams(position);
        }
        findViewById(R.id.scrim).setOnClickListener(v -> finish());
        LinearLayout rows = findViewById(R.id.rows);
        addRow(rows, R.drawable.ic_settings, R.string.tv_settings, 0, SystemSettings.intent(this, Settings.ACTION_SETTINGS));
        addRow(rows, R.drawable.ic_picture, R.string.quick_picture, 0, SystemSettings.displayIntent(this));
        addRow(rows, R.drawable.ic_wifi, R.string.quick_network, 0, SystemSettings.intent(this, Settings.ACTION_WIFI_SETTINGS));
        addRow(rows, R.drawable.ic_apps, R.string.quick_apps, R.string.quick_apps_hint,
                SystemSettings.intent(this, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
        Config cfg = Config.load(this);
        if (cfg.quickFreeMemory) addFreeMemory(rows);
        addAppAlert(rows, cfg.quickAppAlert);
        addPlayStore(rows);
        // Through Home, so it rebuilds with the new choices when Launcher settings closes.
        addRow(rows, R.drawable.ic_home_settings, R.string.launcher_settings, 0,
                new Intent(this, MainActivity.class).setAction(MainActivity.ACTION_LAUNCHER_SETTINGS));
        rows.getChildAt(0).requestFocus();
    }

    /** Settings pressed again while the panel is up. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        finish();
    }

    /** Anything else taking the screen (Home, an app, a screensaver) closes the panel. */
    @Override
    @SuppressWarnings("deprecation")
    protected void onPause() {
        super.onPause();
        finish();
        overridePendingTransition(0, 0);
    }

    /** quick_free_memory: the panel closes at once, and a toast says what came back a moment later. */
    private void addFreeMemory(LinearLayout rows) {
        addRow(rows, R.drawable.ic_apps, R.string.quick_free_memory, 0, null);
        rows.getChildAt(rows.getChildCount() - 1).setOnClickListener(v -> {
            Context app = getApplicationContext();
            ActivityManager am = app.getSystemService(ActivityManager.class);
            long before = available(am);
            freeMemory(app, am);
            // The kernel hands the pages back shortly after the processes go.
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                long after = available(am);
                Toast.makeText(app, app.getString(R.string.quick_free_memory_done,
                        Math.max(0, after - before) >> 20, after >> 20), Toast.LENGTH_LONG).show();
            }, 1500);
            finish();
        });
    }

    /**
     * Ends the background processes of every app with a TV or phone launcher entry. killBackgroundProcesses only
     * reaches processes Android already ranks as background (cached, previous app, plain services), so what is on
     * screen, a player still heard and Home stay; the keyboard and apps with an accessibility service on are
     * spared as well, since the remote's buttons can depend on them. A few dozen quick binder calls.
     */
    static void freeMemory(Context context, ActivityManager am) {
        Set<String> skip = keptPackages(context.getPackageName(),
                Settings.Secure.getString(context.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD),
                Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES));
        for (String category : new String[] {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            for (ResolveInfo ri : context.getPackageManager()
                    .queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category), 0)) {
                if (skip.add(ri.activityInfo.packageName)) am.killBackgroundProcesses(ri.activityInfo.packageName);
            }
        }
    }

    /** Home itself, the keyboard's package and every package with an enabled accessibility service. */
    static Set<String> keptPackages(String self, String inputMethod, String accessibility) {
        Set<String> keep = new HashSet<>();
        keep.add(self);
        String names = (inputMethod == null ? "" : inputMethod) + ":" + (accessibility == null ? "" : accessibility);
        for (String entry : names.split(":")) {
            int slash = entry.indexOf('/');
            if (slash > 0) keep.add(entry.substring(0, slash));
        }
        return keep;
    }

    private static long available(ActivityManager am) {
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(info);
        return info.availMem;
    }

    /**
     * quick_app_alert: a "PatchWall is back" row while that app is on, opening its App info page. Only a system app may
     * disable another, and Android TV Settings hides Disable for any app that can be Home, so a revived stock
     * launcher is disabled again over ADB; the row is there so its return gets noticed. No row while it is off.
     */
    private void addAppAlert(LinearLayout rows, String pkg) {
        if (pkg.isEmpty()) return;
        PackageManager pm = getPackageManager();
        CharSequence label;
        try {
            if (isOff(pm.getApplicationEnabledSetting(pkg))) return;
            android.content.pm.ApplicationInfo app = pm.getApplicationInfo(pkg, 0);
            if (!app.enabled) return;
            label = pm.getApplicationLabel(app);
        } catch (IllegalArgumentException | PackageManager.NameNotFoundException e) {
            return;   // not installed, or hidden from this app by package visibility
        }
        Intent info = SystemSettings.appInfo(this, pkg);
        if (info == null) return;
        addRow(rows, R.drawable.ic_apps, getString(R.string.quick_app_alert_label, label), 0, info);
    }

    /** An enabled setting that means the user, or the firmware, has turned the app off. */
    static boolean isOff(int enabledSetting) {
        return enabledSetting == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                || enabledSetting == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
                || enabledSetting == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED;
    }

    /** The Play Store's TV entry, with its own logo; no row when it is missing or disabled. */
    private void addPlayStore(LinearLayout rows) {
        PackageManager pm = getPackageManager();
        Intent store = pm.getLeanbackLaunchIntentForPackage(PLAY_STORE);
        if (store == null) store = pm.getLaunchIntentForPackage(PLAY_STORE);
        if (store == null) return;
        addRow(rows, R.drawable.ic_apps, R.string.quick_play_store, 0, store);
        ImageView icon = rows.getChildAt(rows.getChildCount() - 1).findViewById(R.id.icon);
        try {
            icon.setImageDrawable(pm.getApplicationIcon(PLAY_STORE));
            icon.setImageTintList(null);
        } catch (PackageManager.NameNotFoundException ignored) {
            // the generic apps icon stays
        }
    }

    private void addRow(LinearLayout rows, int icon, int title, int status, Intent target) {
        addRow(rows, icon, getString(title), status, target);
    }

    private void addRow(LinearLayout rows, int icon, CharSequence title, int status, Intent target) {
        View row = getLayoutInflater().inflate(R.layout.item_input, rows, false);
        ((ImageView) row.findViewById(R.id.icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.title)).setText(title);
        row.findViewById(R.id.dot).setVisibility(View.GONE);
        TextView hint = row.findViewById(R.id.status);
        if (status != 0) hint.setText(status);
        else hint.setVisibility(View.GONE);
        row.setOnClickListener(v -> {
            try {
                startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
            }
            finish();
        });
        rows.addView(row);
    }
}
