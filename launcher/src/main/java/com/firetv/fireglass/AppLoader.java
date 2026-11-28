package com.firetv.fireglass;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Finds launchable apps and splits them into the dock and the grid. Runs off the main thread. */
final class AppLoader {

    static final class Result {
        final List<AppInfo> dock = new ArrayList<>();
        final List<AppInfo> grid = new ArrayList<>();
    }

    static Result load(Context context) {
        PackageManager pm = context.getPackageManager();
        Map<String, ActivityInfo> activities = new LinkedHashMap<>();
        // TV (leanback) activities take priority over phone activities
        collect(pm, Intent.CATEGORY_LEANBACK_LAUNCHER, activities);
        collect(pm, Intent.CATEGORY_LAUNCHER, activities);
        activities.remove(context.getPackageName());

        for (String pkg : context.getResources().getStringArray(R.array.hidden_packages)) {
            activities.remove(pkg);
        }
        for (String pkg : readList(context, "hidden.txt")) {
            activities.remove(pkg);
        }

        Map<String, AppInfo> apps = new LinkedHashMap<>();
        for (ActivityInfo ai : activities.values()) {
            AppInfo app = toApp(pm, ai);
            if (app != null) apps.put(app.packageName, app);
        }

        Result result = new Result();
        List<String> dock = readList(context, "dock.txt");
        if (dock.isEmpty()) {
            dock = Arrays.asList(context.getResources().getStringArray(R.array.dock_packages));
        }

        for (String pkg : dock) {
            AppInfo app = apps.remove(pkg);
            if (app != null && result.dock.size() < 4) {
                result.dock.add(app);
            }
        }

        result.grid.addAll(apps.values());
        Collator collator = Collator.getInstance();
        Collections.sort(result.grid, (a, b) -> collator.compare(a.label, b.label));
        return result;
    }

    static List<String> readList(Context context, String fileName) {
        List<String> pkgs = new ArrayList<>();
        File file = new File(context.getFilesDir(), fileName);
        if (!file.isFile()) return pkgs;
        try (BufferedReader r = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) pkgs.add(line);
            }
        } catch (Exception ignored) {
        }
        return pkgs;
    }

    private static void collect(PackageManager pm, String category, Map<String, ActivityInfo> out) {
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(category);
        for (ResolveInfo ri : pm.queryIntentActivities(intent, 0)) {
            if (!out.containsKey(ri.activityInfo.packageName)) {
                out.put(ri.activityInfo.packageName, ri.activityInfo);
            }
        }
    }

    private static AppInfo toApp(PackageManager pm, ActivityInfo ai) {
        try {
            Intent launch = pm.getLeanbackLaunchIntentForPackage(ai.packageName);
            if (launch == null) launch = pm.getLaunchIntentForPackage(ai.packageName);
            if (launch == null) return null;
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            String label = String.valueOf(ai.loadLabel(pm));
            Drawable banner = ai.loadBanner(pm);
            if (banner == null) banner = ai.applicationInfo.loadBanner(pm);
            Drawable icon = ai.loadIcon(pm);
            int glow = sampleColor(banner != null ? banner : icon);
            AppInfo info = new AppInfo(ai.packageName, label, banner, icon, glow, launch);
            android.util.Log.i("FireGlass", "App: " + ai.packageName + " | " + label + " | banner=" + (banner != null));
            return info;
        } catch (Exception e) {
            return null;
        }
    }

    /** High-speed bulk pixel extraction for ambient dock glow. Recycles bitmap immediately. */
    static int sampleColor(Drawable d) {
        if (d == null) return 0xFF8E8E9E;
        Bitmap bmp = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888);
        Rect old = new Rect(d.getBounds());
        d.setBounds(0, 0, 32, 18);
        d.draw(new Canvas(bmp));
        d.setBounds(old);

        int[] pixels = new int[32 * 18];
        bmp.getPixels(pixels, 0, 32, 0, 0, 32, 18);
        bmp.recycle();

        double sx = 0, sy = 0, ss = 0, wsum = 0;
        float[] hsv = new float[3];
        for (int c : pixels) {
            float a = ((c >>> 24) & 0xFF) / 255f;
            if (a < 0.5f) continue;
            Color.colorToHSV(c, hsv);
            float sat = hsv[1], val = hsv[2];
            if (sat < 0.25f || val < 0.25f) continue;
            double rad = Math.toRadians(hsv[0]);
            double w = sat * val * a;
            sx += Math.cos(rad) * w;
            sy += Math.sin(rad) * w;
            ss += sat * w;
            wsum += w;
        }
        if (wsum == 0) return 0xFF8E8E9E;
        float hue = (float) Math.toDegrees(Math.atan2(sy, sx));
        if (hue < 0) hue += 360f;
        float meanSat = (float) (ss / wsum);
        hsv[0] = hue;
        hsv[1] = Math.min(1f, meanSat * 1.5f + 0.2f);
        hsv[2] = 1f;
        return Color.HSVToColor(hsv);
    }

    private AppLoader() {}
}
