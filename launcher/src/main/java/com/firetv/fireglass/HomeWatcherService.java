package com.firetv.fireglass;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * High-speed Home button interceptor for Fire OS 5.2.9.5.
 * Monitors logcat for Amazon launcher activation and instantly redirects to FireGlass
 * using system-level FullScreenIntent to bypass Amazon Profile abort checks.
 */
public class HomeWatcherService extends Service {

    private static final String TAG = "FireGlass-Watcher";
    private static final String TARGET_ACT = "HomeActivity_vNext";
    private static final String TARGET_PKG = "cmp=com.amazon.tv.launcher";
    private static final int FOREGROUND_NOTIF_ID = 1001;
    private static final int LAUNCH_NOTIF_ID = 1002;

    public static final String ACTION_SET_INTERCEPTOR_ENABLED = "com.firetv.fireglass.action.SET_INTERCEPTOR_ENABLED";
    public static final String EXTRA_ENABLED = "enabled";
    private static final String PREF_NAME = "fireglass_prefs";
    private static final String PREF_KEY_INTERCEPTOR = "interceptor_enabled";

    private static volatile boolean sRunning = false;
    private static volatile boolean sKeepMonitoring = false;
    private static volatile boolean sInterceptorEnabled = true;
    private Thread monitorThread;
    private long lastLaunch = 0;
    private NotificationManager notifManager;

    public static void ensureStarted(Context context) {
        try {
            Intent intent = new Intent(context, HomeWatcherService.class);
            context.startService(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to start service", e);
        }
    }

    public static boolean isRunning() {
        return sRunning;
    }

    public static boolean isRunning(Context context) {
        if (sRunning) return true;
        if (context == null) return false;
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                java.util.List<android.app.ActivityManager.RunningServiceInfo> services = am.getRunningServices(50);
                if (services != null) {
                    String serviceName = HomeWatcherService.class.getName();
                    for (android.app.ActivityManager.RunningServiceInfo si : services) {
                        if (serviceName.equals(si.service.getClassName())) {
                            return true;
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    public static boolean isInterceptorEnabled(Context context) {
        try {
            return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .getBoolean(PREF_KEY_INTERCEPTOR, true);
        } catch (Exception e) {
            return true;
        }
    }

    public static void setInterceptorEnabled(Context context, boolean enabled) {
        try {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(PREF_KEY_INTERCEPTOR, enabled)
                    .commit();

            Intent intent = new Intent(context, HomeWatcherService.class);
            intent.setAction(ACTION_SET_INTERCEPTOR_ENABLED);
            intent.putExtra(EXTRA_ENABLED, enabled);
            context.startService(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to update interceptor state", e);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        sKeepMonitoring = true;
        sInterceptorEnabled = isInterceptorEnabled(this);
        notifManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        startForegroundSilent();
        startMonitor();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        sKeepMonitoring = true;
        if (intent != null && ACTION_SET_INTERCEPTOR_ENABLED.equals(intent.getAction())) {
            sInterceptorEnabled = intent.getBooleanExtra(EXTRA_ENABLED, true);
            Log.i(TAG, "Interceptor state set to: " + sInterceptorEnabled);
        } else {
            sInterceptorEnabled = isInterceptorEnabled(this);
        }
        startForegroundSilent();
        startMonitor();
        return START_STICKY;
    }

    private void startForegroundSilent() {
        try {
            Notification notification = new Notification.Builder(this)
                    .setSmallIcon(R.drawable.logo_badge)
                    .setContentTitle("FireGlass")
                    .setContentText("Home Interceptor Active")
                    .setPriority(Notification.PRIORITY_MIN)
                    .build();
            startForeground(FOREGROUND_NOTIF_ID, notification);
        } catch (Exception e) {
            Log.w(TAG, "startForeground failed: " + e.getMessage());
        }
    }

    private synchronized void startMonitor() {
        if (sRunning) return;
        sRunning = true;

        monitorThread = new Thread(() -> {
            Log.i(TAG, "Logcat monitor thread started");
            Process process = null;
            BufferedReader reader = null;
            try {
                process = Runtime.getRuntime().exec(new String[] {
                        "logcat", "-v", "brief", "-s", "ActivityManager:I"
                });
                reader = new BufferedReader(new InputStreamReader(process.getInputStream()), 1024);

                String line;
                while (sKeepMonitoring && (line = reader.readLine()) != null) {
                    if (sInterceptorEnabled && line.contains("START ") && (line.contains(TARGET_ACT) || line.contains(TARGET_PKG))) {
                        long now = SystemClock.uptimeMillis();
                        if (now - lastLaunch > 300) {
                            lastLaunch = now;
                            Log.i(TAG, "Amazon launcher detected! Intercepting directly to FireGlass...");
                            launchFireGlass();
                        }
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error in logcat monitor stream", e);
            } finally {
                if (reader != null) {
                    try { reader.close(); } catch (Exception ignored) {}
                }
                if (process != null) {
                    process.destroy();
                }
                sRunning = false;
                if (sKeepMonitoring) {
                    try { Thread.sleep(1000); } catch (Exception ignored) {}
                    startMonitor();
                }
            }
        }, "FireGlass-WatcherThread");

        monitorThread.setPriority(Thread.MAX_PRIORITY);
        monitorThread.start();
    }

    private void launchFireGlass() {
        try {
            Intent home = new Intent(this, HomeActivity.class);
            home.setAction(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION);

            PendingIntent pi = PendingIntent.getActivity(
                    this,
                    1001,
                    home,
                    PendingIntent.FLAG_UPDATE_CURRENT
            );

            // Method 1: System-level FullScreenIntent on dedicated channel
            Notification fullScreenNotif = new Notification.Builder(this)
                    .setSmallIcon(R.drawable.banner)
                    .setContentTitle("FireGlass")
                    .setContentText("Home")
                    .setPriority(Notification.PRIORITY_MAX)
                    .setFullScreenIntent(pi, true)
                    .build();

            if (notifManager != null) {
                notifManager.notify(LAUNCH_NOTIF_ID, fullScreenNotif);
                // Auto-dismiss launch notification after dispatch
                notifManager.cancel(LAUNCH_NOTIF_ID);
            }

            // Method 2: Send PendingIntent directly
            try {
                pi.send();
            } catch (Exception ignored) {}

            // Method 3: Direct startActivity as fallback
            try {
                startActivity(home);
            } catch (Exception ignored) {}

            // Evict background Amazon launcher RAM immediately
            try {
                android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                if (am != null) {
                    am.killBackgroundProcesses("com.amazon.tv.launcher");
                }
            } catch (Exception ignored) {}

        } catch (Exception e) {
            Log.e(TAG, "launchFireGlass failed", e);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        sKeepMonitoring = false;
        sRunning = false;
        if (monitorThread != null) {
            monitorThread.interrupt();
        }
        stopForeground(true);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
