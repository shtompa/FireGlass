package com.firetv.fireglass;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;

/**
 * Ensures FireGlass and its Home interceptor start immediately upon Fire TV boot,
 * network initialization, or display wake-up.
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "FireGlass-Boot";
    private static long sLastTrigger = 0;

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent != null ? intent.getAction() : "";
        Log.i(TAG, "BootReceiver triggered by action: " + action);

        // Ensure background Home button watcher service is active immediately
        HomeWatcherService.ensureStarted(context);

        // Debounce rapid multiple broadcasts (e.g., connectivity + wifi state)
        long now = SystemClock.uptimeMillis();
        if (now - sLastTrigger < 1500) {
            return;
        }
        sLastTrigger = now;

        // Bring FireGlass to foreground
        Intent homeIntent = new Intent(context, HomeActivity.class);
        homeIntent.setAction(Intent.ACTION_MAIN);
        homeIntent.addCategory(Intent.CATEGORY_HOME);
        homeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_NO_ANIMATION);

        try {
            context.startActivity(homeIntent);
            Log.i(TAG, "Started HomeActivity from BootReceiver");
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch HomeActivity on boot", e);
        }

        // Purge background stock launcher memory
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                am.killBackgroundProcesses("com.amazon.tv.launcher");
            }
        } catch (Exception ignored) {}
    }
}
