package com.firetv.fireglass;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SettingsActivity extends Activity {

    public static class SettingItem {
        final int id;
        final int iconRes;
        final String title;
        final String subtitle;
        String value;
        final Runnable action;

        public SettingItem(int id, int iconRes, String title, String subtitle, String value, Runnable action) {
            this.id = id;
            this.iconRes = iconRes;
            this.title = title;
            this.subtitle = subtitle;
            this.value = value;
            this.action = action;
        }
    }

    private RecyclerView settingsRecycler;
    private SettingsAdapter adapter;
    private final List<SettingItem> items = new ArrayList<>();
    private int lastFocusedPosition = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        TextView title = (TextView) findViewById(R.id.settingsTitle);
        TextView subtitle = (TextView) findViewById(R.id.settingsSubtitle);
        TextClock clock = (TextClock) findViewById(R.id.settingsClock);
        TextClock date = (TextClock) findViewById(R.id.settingsDate);
        if (title != null) title.setTypeface(Fonts.medium(this));
        if (subtitle != null) subtitle.setTypeface(Fonts.regular(this));
        if (clock != null) clock.setTypeface(Fonts.outfit(this, 600));
        if (date != null) date.setTypeface(Fonts.regular(this));

        HomeWatcherService.ensureStarted(this);

        settingsRecycler = (RecyclerView) findViewById(R.id.settingsRecycler);
        settingsRecycler.setLayoutManager(new GridLayoutManager(this, 2));
        settingsRecycler.setHasFixedSize(true);

        buildSettingsList();
        adapter = new SettingsAdapter(items);
        settingsRecycler.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (items.size() >= 12) {
            items.get(0).value = getWifiStatus();
            items.get(1).value = getStorageFree();
            items.get(6).value = HomeWatcherService.isInterceptorEnabled(this) ? "FireGlass" : "Stock Amazon";
            items.get(7).value = HomeWatcherService.isRunning(this) ? "Active" : "Stopped";
            if (adapter != null) {
                adapter.notifyItemChanged(0);
                adapter.notifyItemChanged(1);
                adapter.notifyItemChanged(6);
                adapter.notifyItemChanged(7);
            }
        }
        settingsRecycler.post(new Runnable() {
            @Override
            public void run() {
                RecyclerView.ViewHolder vh = settingsRecycler.findViewHolderForAdapterPosition(lastFocusedPosition);
                if (vh != null) {
                    vh.itemView.requestFocus();
                }
            }
        });
    }

    private void buildSettingsList() {
        items.clear();

        // 1. Network & Wi-Fi
        items.add(new SettingItem(
                1,
                R.drawable.ic_wifi,
                "Network & Wi-Fi",
                "Manage Wi-Fi networks & status",
                getWifiStatus(),
                new Runnable() {
                    @Override
                    public void run() {
                        Intent intent = new Intent();
                        intent.setComponent(new ComponentName(
                                "com.amazon.tv.settings.v2",
                                "com.amazon.tv.settings.v2.tv.network.NetworkActivity"
                        ));
                        safeLaunch(intent, "android.settings.PICK_WIFI_NETWORK");
                    }
                }
        ));

        // 2. Applications & Storage
        items.add(new SettingItem(
                2,
                R.drawable.ic_appstore,
                "Applications & Storage",
                "Manage apps, storage & cache",
                getStorageFree(),
                new Runnable() {
                    @Override
                    public void run() {
                        showApplicationsMenu();
                    }
                }
        ));

        // 3. Display & Audio
        items.add(new SettingItem(
                3,
                R.drawable.ic_input,
                "Display & Audio",
                "Resolution, audio output & HDMI CEC",
                "Display",
                new Runnable() {
                    @Override
                    public void run() {
                        Intent intent = new Intent();
                        intent.setComponent(new ComponentName(
                                "com.amazon.tv.settings.v2",
                                "com.amazon.tv.settings.v2.tv.display_sounds.DisplayAndSoundsActivity"
                        ));
                        safeLaunch(intent, "android.settings.DISPLAY_SETTINGS");
                    }
                }
        ));

        // 4. Remotes & Bluetooth Devices
        items.add(new SettingItem(
                4,
                R.drawable.ic_remote,
                "Remotes & Bluetooth",
                "Alexa Voice Remote & gamepads",
                "Controllers",
                new Runnable() {
                    @Override
                    public void run() {
                        Intent intent = new Intent();
                        intent.setComponent(new ComponentName(
                                "com.amazon.tv.settings.v2",
                                "com.amazon.tv.settings.v2.tv.controllers_bluetooth_devices.ControllersAndBluetoothActivity"
                        ));
                        safeLaunch(intent, "android.settings.CONTROLLERS_SETTINGS");
                    }
                }
        ));

        // 5. My Fire TV (Device & Developer Options)
        items.add(new SettingItem(
                5,
                R.drawable.ic_device,
                "My Fire TV",
                "About, Developer Options & ADB",
                "Device Info",
                new Runnable() {
                    @Override
                    public void run() {
                        Intent intent = new Intent();
                        intent.setComponent(new ComponentName(
                                "com.amazon.tv.settings.v2",
                                "com.amazon.tv.settings.v2.tv.device.DeviceActivity"
                        ));
                        safeLaunch(intent, "android.settings.APPLICATION_DEVELOPMENT_SETTINGS");
                    }
                }
        ));

        // 6. Screensaver & Ambient Display
        items.add(new SettingItem(
                6,
                R.drawable.ic_screensaver,
                "Screensaver",
                "Ambient photos, slide style & timeout",
                "Screensaver",
                new Runnable() {
                    @Override
                    public void run() {
                        Intent intent = new Intent();
                        intent.setComponent(new ComponentName(
                                "com.amazon.ftv.screensaver",
                                "com.amazon.ftv.screensaver.app.settings.ScreensaverActivity"
                        ));
                        safeLaunch(intent, null);
                    }
                }
        ));

        // 7. Default Launcher & Redirection
        items.add(new SettingItem(
                7,
                R.drawable.logo_badge,
                "Default Launcher",
                "Switch launcher & Home button redirection",
                HomeWatcherService.isInterceptorEnabled(this) ? "FireGlass" : "Stock Amazon",
                new Runnable() {
                    @Override
                    public void run() {
                        showLauncherPickerModal();
                    }
                }
        ));

        // 8. Launcher Protection Daemon Status
        items.add(new SettingItem(
                8,
                R.drawable.ic_shield,
                "Launcher Daemon",
                "Home button interceptor service",
                HomeWatcherService.isRunning(this) ? "Active" : "Stopped",
                new Runnable() {
                    @Override
                    public void run() {
                        showDaemonInfo();
                    }
                }
        ));

        // 9. Reload Launcher Apps Catalog
        items.add(new SettingItem(
                9,
                R.drawable.ic_refresh,
                "Reload App Catalog",
                "Rescan sideloaded and updated apps",
                "Rescan",
                new Runnable() {
                    @Override
                    public void run() {
                        reloadApps();
                    }
                }
        ));

        // 10. System Software Updates
        items.add(new SettingItem(
                10,
                R.drawable.ic_update,
                "System Updates",
                "Check & install Fire OS updates",
                "Check Now",
                new Runnable() {
                    @Override
                    public void run() {
                        Intent intent = new Intent("com.amazon.device.settings.about.action.CHECK_FOR_UPDATES");
                        safeLaunch(intent, "android.settings.APPLICATION_DEVELOPMENT_SETTINGS");
                    }
                }
        ));

        // 11. Sleep / Standby Mode
        items.add(new SettingItem(
                11,
                R.drawable.ic_sleep,
                "Sleep Now",
                "Put Fire TV Stick into standby mode",
                "Standby",
                new Runnable() {
                    @Override
                    public void run() {
                        triggerSleep();
                    }
                }
        ));

        // 12. Restart Firestick
        items.add(new SettingItem(
                12,
                R.drawable.ic_restart,
                "Restart Device",
                "Cleanly reboot the Fire TV Stick",
                "Reboot",
                new Runnable() {
                    @Override
                    public void run() {
                        promptRestart();
                    }
                }
        ));
    }

    private void safeLaunch(Intent intent, String fallbackAction) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        } catch (Exception e) {
            if (fallbackAction != null) {
                try {
                    Intent fallback = new Intent(fallbackAction);
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(fallback);
                    return;
                } catch (Exception ignored) {}
            }
            Toast.makeText(this, "Unable to open subsystem", Toast.LENGTH_SHORT).show();
        }
    }

    private void triggerSleep() {
        Toast.makeText(this, "Entering Sleep Mode...", Toast.LENGTH_SHORT).show();
        // 1. Direct signal to daemon (Log.e is never stripped by ProGuard)
        Log.e("FireGlass-Control", "ACTION_SLEEP");

        // 2. Direct injection attempt if permissions permit
        AsyncTask.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    Runtime.getRuntime().exec("input keyevent 223");
                } catch (Exception ignored) {}
            }
        });

        // 3. Fallback: If daemon is not active and screen remains on, launch Fire TV Quick Settings HUD
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                    if (pm != null && pm.isScreenOn()) {
                        Intent hudIntent = new Intent();
                        hudIntent.setComponent(new ComponentName(
                                "com.amazon.tv.settings.v2",
                                "com.amazon.tv.settings.v2.hud.HudActivity"
                        ));
                        hudIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(hudIntent);
                    }
                } catch (Exception ignored) {}
            }
        }, 400);
    }

    private void promptRestart() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.75f);
        }

        Context ctx = this;
        float density = getResources().getDisplayMetrics().density;
        int widthPx = (int) (460 * density);

        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundResource(R.drawable.dialog_modal_bg);
        int pad = (int) (28 * density);
        layout.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText("Restart Fire TV Stick?");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setTypeface(Fonts.medium(ctx));
        layout.addView(title);

        TextView desc = new TextView(ctx);
        desc.setText("Your device will reboot cleanly and return automatically to FireGlass.");
        desc.setTextColor(0xD9FFFFFF);
        desc.setTextSize(14);
        desc.setTypeface(Fonts.regular(ctx));
        desc.setLineSpacing(0, 1.25f);
        desc.setPadding(0, (int) (12 * density), 0, (int) (26 * density));
        layout.addView(desc);

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END);

        final TextView btnCancel = new TextView(ctx);
        btnCancel.setText("Cancel");
        btnCancel.setTextColor(Color.WHITE);
        btnCancel.setTextSize(15);
        btnCancel.setTypeface(Fonts.medium(ctx));
        btnCancel.setFocusable(true);
        btnCancel.setClickable(true);
        btnCancel.setBackgroundResource(R.drawable.btn_modal_selector);
        btnCancel.setPadding((int) (22 * density), (int) (11 * density), (int) (22 * density), (int) (11 * density));
        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        final TextView btnRestart = new TextView(ctx);
        btnRestart.setText("Restart Now");
        btnRestart.setTextColor(getResources().getColorStateList(R.color.btn_danger_text_color));
        btnRestart.setTextSize(15);
        btnRestart.setTypeface(Fonts.medium(ctx));
        btnRestart.setFocusable(true);
        btnRestart.setClickable(true);
        btnRestart.setBackgroundResource(R.drawable.btn_danger_selector);
        btnRestart.setPadding((int) (24 * density), (int) (11 * density), (int) (24 * density), (int) (11 * density));
        LinearLayout.LayoutParams restartLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        restartLp.setMargins((int) (14 * density), 0, 0, 0);
        btnRestart.setLayoutParams(restartLp);
        btnRestart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                Toast.makeText(SettingsActivity.this, "Rebooting device...", Toast.LENGTH_LONG).show();

                // 1. Direct signal to daemon (Log.e is never stripped by ProGuard)
                Log.e("FireGlass-Control", "ACTION_REBOOT");

                // 2. Direct reboot try
                AsyncTask.execute(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Runtime.getRuntime().exec("reboot");
                        } catch (Exception ignored) {}
                    }
                });

                // 3. Fallback: If daemon is not running, launch DeviceActivity where Restart is 1-click
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Intent intent = new Intent();
                            intent.setComponent(new ComponentName(
                                    "com.amazon.tv.settings.v2",
                                    "com.amazon.tv.settings.v2.tv.device.DeviceActivity"
                            ));
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                        } catch (Exception ignored) {}
                    }
                }, 1200);
            }
        });

        btnRow.addView(btnCancel);
        btnRow.addView(btnRestart);
        layout.addView(btnRow);

        dialog.setContentView(layout, new ViewGroup.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
        btnRestart.requestFocus();
    }

    private void reloadApps() {
        Toast.makeText(this, "Scanning installed apps...", Toast.LENGTH_SHORT).show();
        AsyncTask.execute(new Runnable() {
            @Override
            public void run() {
                AppLoader.load(SettingsActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(SettingsActivity.this, "App catalog updated", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
            }
        });
    }

    private void showApplicationsMenu() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.75f);
        }

        Context ctx = this;
        float density = getResources().getDisplayMetrics().density;
        int widthPx = (int) (460 * density);

        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundResource(R.drawable.dialog_modal_bg);
        int pad = (int) (24 * density);
        layout.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText("Applications & Storage");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setTypeface(Fonts.medium(ctx));
        layout.addView(title);

        TextView desc = new TextView(ctx);
        desc.setText("Manage installed Fire TV apps, clear caches, or restore hidden apps.");
        desc.setTextColor(0xD9FFFFFF);
        desc.setTextSize(14);
        desc.setTypeface(Fonts.regular(ctx));
        desc.setPadding(0, (int) (8 * density), 0, (int) (16 * density));
        layout.addView(desc);

        // 1. Fire OS Manage Applications
        TextView opt1 = createMenuButton(ctx, "Manage Installed Applications (" + getStorageFree() + ")", new Runnable() {
            @Override
            public void run() {
                dialog.dismiss();
                Intent intent = new Intent();
                intent.setComponent(new ComponentName(
                        "com.amazon.tv.settings.v2",
                        "com.amazon.tv.settings.v2.tv.applications.ApplicationsActivity"
                ));
                safeLaunch(intent, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
            }
        });
        layout.addView(opt1);

        // 2. Manage Hidden Apps
        TextView opt2 = createMenuButton(ctx, "Manage Hidden Apps (Restore)", new Runnable() {
            @Override
            public void run() {
                dialog.dismiss();
                showHiddenAppsDialog();
            }
        });
        layout.addView(opt2);

        // 3. Cancel
        TextView optCancel = createMenuButton(ctx, "Cancel", new Runnable() {
            @Override
            public void run() {
                dialog.dismiss();
            }
        });
        layout.addView(optCancel);

        dialog.setContentView(layout, new ViewGroup.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
        opt1.requestFocus();
    }

    private TextView createMenuButton(Context ctx, String text, final Runnable action) {
        float density = ctx.getResources().getDisplayMetrics().density;
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(15);
        btn.setTypeface(Fonts.medium(ctx));
        btn.setFocusable(true);
        btn.setClickable(true);
        btn.setBackgroundResource(R.drawable.btn_modal_selector);
        btn.setPadding((int) (18 * density), (int) (12 * density), (int) (18 * density), (int) (12 * density));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, (int) (6 * density), 0, 0);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        return btn;
    }

    private void showHiddenAppsDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.75f);
        }

        final Context ctx = this;
        float density = getResources().getDisplayMetrics().density;
        int widthPx = (int) (480 * density);

        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundResource(R.drawable.dialog_modal_bg);
        int pad = (int) (24 * density);
        layout.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText("Manage Hidden Apps");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setTypeface(Fonts.medium(ctx));
        layout.addView(title);

        final List<String> hidden = AppLoader.readList(ctx, "hidden.txt");
        if (hidden.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setText("No apps are currently hidden.\n\nYou can hide any app from the Home screen by highlighting it and pressing MENU (☰) or holding SELECT.");
            empty.setTextColor(0xD9FFFFFF);
            empty.setTextSize(14);
            empty.setTypeface(Fonts.regular(ctx));
            empty.setPadding(0, (int) (14 * density), 0, (int) (20 * density));
            layout.addView(empty);

            TextView btnClose = createMenuButton(ctx, "Close", new Runnable() {
                @Override
                public void run() {
                    dialog.dismiss();
                }
            });
            layout.addView(btnClose);
            dialog.setContentView(layout, new ViewGroup.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT));
            dialog.show();
            btnClose.requestFocus();
            return;
        }

        TextView desc = new TextView(ctx);
        desc.setText("Click an app below to unhide it and restore it to your home screen:");
        desc.setTextColor(0xD9FFFFFF);
        desc.setTextSize(14);
        desc.setTypeface(Fonts.regular(ctx));
        desc.setPadding(0, (int) (8 * density), 0, (int) (12 * density));
        layout.addView(desc);

        android.content.pm.PackageManager pm = ctx.getPackageManager();
        for (final String pkg : new ArrayList<String>(hidden)) {
            String appLabel = pkg;
            try {
                android.content.pm.ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                appLabel = String.valueOf(pm.getApplicationLabel(ai));
            } catch (Exception ignored) {}

            TextView appRow = createMenuButton(ctx, "Unhide: " + appLabel, new Runnable() {
                @Override
                public void run() {
                    hidden.remove(pkg);
                    saveHiddenList(ctx, hidden);
                    Toast.makeText(ctx, "Restored app to home screen", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    AsyncTask.execute(new Runnable() {
                        @Override
                        public void run() {
                            AppLoader.load(ctx);
                        }
                    });
                    if (!hidden.isEmpty()) {
                        showHiddenAppsDialog();
                    }
                }
            });
            layout.addView(appRow);
        }

        TextView btnClose = createMenuButton(ctx, "Done", new Runnable() {
            @Override
            public void run() {
                dialog.dismiss();
            }
        });
        layout.addView(btnClose);

        dialog.setContentView(layout, new ViewGroup.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
    }

    private void saveHiddenList(Context ctx, List<String> list) {
        File f = new File(ctx.getFilesDir(), "hidden.txt");
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f)) {
            for (String s : list) {
                fos.write((s + "\n").getBytes());
            }
        } catch (Exception ignored) {}
    }

    private void showLauncherPickerModal() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.75f);
        }

        final Context ctx = this;
        float density = getResources().getDisplayMetrics().density;
        int widthPx = (int) (480 * density);

        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundResource(R.drawable.dialog_modal_bg);
        int pad = (int) (26 * density);
        layout.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText("Default Launcher");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setTypeface(Fonts.medium(ctx));
        layout.addView(title);

        TextView desc = new TextView(ctx);
        desc.setText("Select your primary launcher and configure remote Home button redirection.");
        desc.setTextColor(0xD9FFFFFF);
        desc.setTextSize(14);
        desc.setTypeface(Fonts.regular(ctx));
        desc.setPadding(0, (int) (8 * density), 0, (int) (18 * density));
        layout.addView(desc);

        final boolean[] isInterceptorActive = new boolean[] { HomeWatcherService.isInterceptorEnabled(ctx) };

        // 1. Home Key Redirection Toggle (dynamic in-place switch)
        final TextView btnToggle = createMenuButton(ctx, "", null);
        final Runnable updateToggleDisplay = new Runnable() {
            @Override
            public void run() {
                if (isInterceptorActive[0]) {
                    btnToggle.setText("Home Button: Redirect to FireGlass (Active)");
                    btnToggle.setTextColor(0xFF4ADE80); // Emerald Green
                } else {
                    btnToggle.setText("Home Button: Stock Amazon Launcher (Paused)");
                    btnToggle.setTextColor(0xFFFBBF24); // Warm Amber
                }
            }
        };
        updateToggleDisplay.run();

        btnToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isInterceptorActive[0] = !isInterceptorActive[0];
                HomeWatcherService.setInterceptorEnabled(ctx, isInterceptorActive[0]);
                updateToggleDisplay.run();
                if (items.size() >= 12) {
                    items.get(6).value = isInterceptorActive[0] ? "FireGlass" : "Stock Amazon";
                    adapter.notifyItemChanged(6);
                }
                Toast.makeText(ctx, isInterceptorActive[0]
                        ? "Home redirection active: FireGlass protected"
                        : "Home redirection paused: Amazon Home will open on Home press",
                        Toast.LENGTH_SHORT).show();
            }
        });
        layout.addView(btnToggle);

        // 2. Open FireGlass Home
        TextView btnFireGlass = createMenuButton(ctx, "Open FireGlass Home", new Runnable() {
            @Override
            public void run() {
                HomeWatcherService.setInterceptorEnabled(ctx, true);
                if (items.size() >= 12) {
                    items.get(6).value = "FireGlass";
                    adapter.notifyItemChanged(6);
                }
                dialog.dismiss();
                Intent intent = new Intent(ctx, HomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            }
        });
        layout.addView(btnFireGlass);

        // 3. Switch to Stock Amazon Launcher
        TextView btnAmazon = createMenuButton(ctx, "Switch to Stock Amazon Fire TV Home", new Runnable() {
            @Override
            public void run() {
                HomeWatcherService.setInterceptorEnabled(ctx, false);
                if (items.size() >= 12) {
                    items.get(6).value = "Stock Amazon";
                    adapter.notifyItemChanged(6);
                }
                dialog.dismiss();
                Toast.makeText(ctx, "Switching to Amazon Launcher...", Toast.LENGTH_SHORT).show();
                try {
                    Intent intent = new Intent(Intent.ACTION_MAIN);
                    intent.setComponent(new ComponentName(
                            "com.amazon.tv.launcher",
                            "com.amazon.tv.launcher.ui.HomeActivity_vNext"
                    ));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                } catch (Exception e) {
                    try {
                        Intent fallback = ctx.getPackageManager().getLaunchIntentForPackage("com.amazon.tv.launcher");
                        if (fallback != null) {
                            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(fallback);
                        }
                    } catch (Exception ignored) {}
                }
                finish();
            }
        });
        layout.addView(btnAmazon);

        // 4. Discover any third-party sideloaded launchers (Wolf, Leanback, Projectivy, etc.)
        try {
            PackageManager pm = getPackageManager();
            Set<String> seenPackages = new HashSet<>();

            List<Intent> queryIntents = new ArrayList<>();
            queryIntents.add(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));
            queryIntents.add(new Intent(Intent.ACTION_MAIN).addCategory("fireos.intent.category.MAIN_HOME"));

            for (Intent qi : queryIntents) {
                List<ResolveInfo> list = pm.queryIntentActivities(qi, 0);
                if (list != null) {
                    for (final ResolveInfo ri : list) {
                        if (ri.activityInfo == null) continue;
                        final String pkg = ri.activityInfo.packageName;
                        if (pkg == null || pkg.startsWith("com.amazon.") || pkg.startsWith("com.firetv.fireglass")) {
                            continue;
                        }
                        if (seenPackages.contains(pkg)) continue;
                        seenPackages.add(pkg);

                        final String label = ri.loadLabel(pm).toString();
                        TextView btnOther = createMenuButton(ctx, "Switch to " + label, new Runnable() {
                            @Override
                            public void run() {
                                HomeWatcherService.setInterceptorEnabled(ctx, false);
                                if (items.size() >= 12) {
                                    items.get(6).value = label;
                                    adapter.notifyItemChanged(6);
                                }
                                dialog.dismiss();
                                Intent intent = new Intent(Intent.ACTION_MAIN);
                                intent.setClassName(pkg, ri.activityInfo.name);
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                                try {
                                    startActivity(intent);
                                    finish();
                                } catch (Exception ex) {
                                    Toast.makeText(ctx, "Failed to launch " + label, Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                        layout.addView(btnOther);
                    }
                }
            }
        } catch (Exception ignored) {}

        // 5. Done button
        TextView btnClose = createMenuButton(ctx, "Done", new Runnable() {
            @Override
            public void run() {
                dialog.dismiss();
            }
        });
        layout.addView(btnClose);

        dialog.setContentView(layout, new ViewGroup.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
        btnToggle.requestFocus();
    }

    private void showDaemonInfo() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.75f);
        }

        final Context ctx = this;
        float density = getResources().getDisplayMetrics().density;
        int widthPx = (int) (460 * density);

        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundResource(R.drawable.dialog_modal_bg);
        int pad = (int) (28 * density);
        layout.setPadding(pad, pad, pad, pad);

        boolean running = HomeWatcherService.isRunning(this);
        boolean interceptorEnabled = HomeWatcherService.isInterceptorEnabled(this);

        TextView title = new TextView(ctx);
        title.setText(running ? "Home Button Protection: Active" : "Home Button Protection: Inactive");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setTypeface(Fonts.medium(ctx));
        layout.addView(title);

        TextView desc = new TextView(ctx);
        StringBuilder sb = new StringBuilder();
        sb.append("Status: ").append(running ? "Running (:watcher isolated)" : "Stopped").append("\n");
        sb.append("Interception: ").append(interceptorEnabled ? "Enabled (FireGlass Protected)" : "Paused (Stock Launcher Allowed)").append("\n\n");
        if (running) {
            sb.append("FireGlass interceptor service is running in an isolated background process. Remote Home clicks are automatically redirected to FireGlass, preventing Amazon stock launcher from loading.");
        } else {
            sb.append("The background interceptor is currently stopped. Pressing the remote Home button might return to the default Amazon launcher.");
        }
        desc.setText(sb.toString());
        desc.setTextColor(0xD9FFFFFF);
        desc.setTextSize(14);
        desc.setTypeface(Fonts.regular(ctx));
        desc.setLineSpacing(0, 1.25f);
        desc.setPadding(0, (int) (12 * density), 0, (int) (26 * density));
        layout.addView(desc);

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END);

        if (!running) {
            final TextView btnStart = new TextView(ctx);
            btnStart.setText("Start Service");
            btnStart.setTextColor(Color.WHITE);
            btnStart.setTextSize(15);
            btnStart.setTypeface(Fonts.medium(ctx));
            btnStart.setFocusable(true);
            btnStart.setClickable(true);
            btnStart.setBackgroundResource(R.drawable.btn_modal_selector);
            btnStart.setPadding((int) (22 * density), (int) (11 * density), (int) (22 * density), (int) (11 * density));
            btnStart.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    HomeWatcherService.ensureStarted(ctx);
                    if (items.size() >= 12) {
                        items.get(7).value = "Active";
                        adapter.notifyItemChanged(7);
                    }
                    Toast.makeText(ctx, "Interceptor service started", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }
            });
            btnRow.addView(btnStart);
        }

        final TextView btnOk = new TextView(ctx);
        btnOk.setText("Done");
        btnOk.setTextColor(Color.WHITE);
        btnOk.setTextSize(15);
        btnOk.setTypeface(Fonts.medium(ctx));
        btnOk.setFocusable(true);
        btnOk.setClickable(true);
        btnOk.setBackgroundResource(R.drawable.btn_modal_selector);
        btnOk.setPadding((int) (28 * density), (int) (11 * density), (int) (28 * density), (int) (11 * density));
        if (!running) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins((int) (12 * density), 0, 0, 0);
            btnOk.setLayoutParams(lp);
        }
        btnOk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        btnRow.addView(btnOk);
        layout.addView(btnRow);

        dialog.setContentView(layout, new ViewGroup.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
        btnOk.requestFocus();
    }

    private String getWifiStatus() {
        try {
            WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifi != null && wifi.isWifiEnabled()) {
                WifiInfo info = wifi.getConnectionInfo();
                if (info != null && info.getNetworkId() != -1) {
                    String ssid = info.getSSID();
                    if (ssid != null) {
                        if (ssid.startsWith("\"") && ssid.endsWith("\"") && ssid.length() >= 2) {
                            ssid = ssid.substring(1, ssid.length() - 1);
                        }
                        if (!"<unknown ssid>".equalsIgnoreCase(ssid) && !ssid.isEmpty()) {
                            return ssid;
                        }
                    }
                    return "Connected";
                }
            }
            return "Disconnected";
        } catch (Exception e) {
            return "Wi-Fi";
        }
    }

    private String getStorageFree() {
        try {
            File path = Environment.getDataDirectory();
            StatFs stat = new StatFs(path.getPath());
            long freeBytes = stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
            double gb = freeBytes / (1024.0 * 1024.0 * 1024.0);
            return String.format(Locale.US, "%.1f GB Free", gb);
        } catch (Exception e) {
            return "Storage";
        }
    }

    private class SettingsAdapter extends RecyclerView.Adapter<SettingsAdapter.ViewHolder> {
        private final List<SettingItem> data;
        private final DecelerateInterpolator interpolator = new DecelerateInterpolator();

        SettingsAdapter(List<SettingItem> data) {
            this.data = data;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_setting_card, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(final ViewHolder holder, int position) {
            final SettingItem item = data.get(position);
            holder.cardIcon.setImageResource(item.iconRes);
            holder.cardTitle.setText(item.title);
            holder.cardTitle.setTypeface(Fonts.medium(holder.itemView.getContext()));
            holder.cardSubtitle.setText(item.subtitle);
            holder.cardSubtitle.setTypeface(Fonts.regular(holder.itemView.getContext()));
            holder.cardValue.setText(item.value);
            holder.cardValue.setTypeface(Fonts.regular(holder.itemView.getContext()));

            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (item.action != null) {
                        item.action.run();
                    }
                }
            });

            holder.itemView.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override
                public void onFocusChange(View v, boolean hasFocus) {
                    if (hasFocus) {
                        lastFocusedPosition = holder.getAdapterPosition();
                        v.animate()
                                .scaleX(1.04f)
                                .scaleY(1.04f)
                                .setDuration(120)
                                .setInterpolator(interpolator)
                                .start();
                        holder.cardTitle.setTextColor(Color.WHITE);
                        holder.cardSubtitle.setTextColor(0xE6FFFFFF);
                    } else {
                        v.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(120)
                                .setInterpolator(interpolator)
                                .start();
                        holder.cardTitle.setTextColor(Color.WHITE);
                        holder.cardSubtitle.setTextColor(0x99FFFFFF);
                    }
                }
            });
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ImageView cardIcon;
            final TextView cardTitle;
            final TextView cardSubtitle;
            final TextView cardValue;
            final ImageView cardChevron;

            ViewHolder(View itemView) {
                super(itemView);
                cardIcon = (ImageView) itemView.findViewById(R.id.cardIcon);
                cardTitle = (TextView) itemView.findViewById(R.id.cardTitle);
                cardSubtitle = (TextView) itemView.findViewById(R.id.cardSubtitle);
                cardValue = (TextView) itemView.findViewById(R.id.cardValue);
                cardChevron = (ImageView) itemView.findViewById(R.id.cardChevron);
            }
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (isTaskRoot()) {
                Intent intent = new Intent(this, HomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
            }
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
