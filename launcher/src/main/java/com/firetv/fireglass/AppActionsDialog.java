package com.firetv.fireglass;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * TV-Native action dialog opened by the Alexa remote MENU (☰) button.
 * Allows Pinning/Unpinning from dock, Hiding apps, and opening App Info/Uninstall.
 */
public class AppActionsDialog extends Dialog {

    interface Callback {
        void onActionCompleted();
    }

    private final AppInfo app;
    private final boolean isDocked;
    private final Callback callback;
    private LinearLayout menuLayout;
    private int selectedIndex = 0;
    private final List<View> itemViews = new ArrayList<>();

    public AppActionsDialog(Context context, AppInfo app, boolean isDocked, Callback callback) {
        super(context);
        this.app = app;
        this.isDocked = isDocked;
        this.callback = callback;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.70f);
        }

        Context ctx = getContext();
        float density = ctx.getResources().getDisplayMetrics().density;

        menuLayout = new LinearLayout(ctx);
        menuLayout.setOrientation(LinearLayout.VERTICAL);
        menuLayout.setBackgroundResource(R.drawable.menu_bg);
        int pad = Math.round(16 * density);
        menuLayout.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(ctx);
        title.setText(app.label);
        title.setTypeface(Fonts.outfit(ctx, 600));
        title.setTextColor(Color.WHITE);
        title.setTextSize(18);
        title.setPadding(0, 0, 0, Math.round(12 * density));
        menuLayout.addView(title);

        // Action 1: Toggle Dock
        String dockText = isDocked ? "Remove from Top Dock" : "Pin to Top Dock";
        addMenuItem(dockText, () -> {
            toggleDock();
            dismiss();
            if (callback != null) callback.onActionCompleted();
        });

        // Action 2: Hide App
        addMenuItem("Hide App", () -> {
            hideApp();
            dismiss();
            if (callback != null) callback.onActionCompleted();
        });

        // Action 3: App Info / Uninstall
        addMenuItem("App Info / Uninstall", () -> {
            dismiss();
            try {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(Uri.parse("package:" + app.packageName));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(ctx, "Could not open settings", Toast.LENGTH_SHORT).show();
            }
        });

        setContentView(menuLayout, new ViewGroup.LayoutParams(
                Math.round(280 * density), ViewGroup.LayoutParams.WRAP_CONTENT));

        updateSelection();
    }

    private void addMenuItem(String text, Runnable action) {
        Context ctx = getContext();
        float density = ctx.getResources().getDisplayMetrics().density;
        TextView row = new TextView(ctx);
        row.setText(text);
        row.setTypeface(Fonts.outfit(ctx, 400));
        row.setTextColor(Color.WHITE);
        row.setTextSize(15);
        int vPad = Math.round(10 * density);
        int hPad = Math.round(14 * density);
        row.setPadding(hPad, vPad, hPad, vPad);
        row.setTag(action);
        menuLayout.addView(row);
        itemViews.add(row);
    }

    private void updateSelection() {
        for (int i = 0; i < itemViews.size(); i++) {
            itemViews.get(i).setBackgroundResource(i == selectedIndex ? R.drawable.menu_row_selected : 0);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
            if (selectedIndex > 0) {
                selectedIndex--;
                updateSelection();
            }
            return true;
        } else if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (selectedIndex < itemViews.size() - 1) {
                selectedIndex++;
                updateSelection();
            }
            return true;
        } else if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            Runnable action = (Runnable) itemViews.get(selectedIndex).getTag();
            if (action != null) action.run();
            return true;
        } else if (keyCode == KeyEvent.KEYCODE_BACK) {
            dismiss();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void toggleDock() {
        Context ctx = getContext();
        List<String> dock = AppLoader.readList(ctx, "dock.txt");
        if (dock.isEmpty()) {
            dock = new ArrayList<>(java.util.Arrays.asList(
                    ctx.getResources().getStringArray(R.array.dock_packages)));
        }
        if (isDocked) {
            dock.remove(app.packageName);
        } else {
            if (!dock.contains(app.packageName)) {
                dock.add(0, app.packageName);
                if (dock.size() > 4) dock = dock.subList(0, 4);
            }
        }
        writeList(ctx, "dock.txt", dock);
    }

    private void hideApp() {
        Context ctx = getContext();
        List<String> hidden = AppLoader.readList(ctx, "hidden.txt");
        if (!hidden.contains(app.packageName)) {
            hidden.add(app.packageName);
            writeList(ctx, "hidden.txt", hidden);
        }
    }

    private void writeList(Context ctx, String fileName, List<String> list) {
        File f = new File(ctx.getFilesDir(), fileName);
        try (FileOutputStream fos = new FileOutputStream(f)) {
            for (String s : list) {
                fos.write((s + "\n").getBytes());
            }
        } catch (Exception ignored) {
        }
    }
}
