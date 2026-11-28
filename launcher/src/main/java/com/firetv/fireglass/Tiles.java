package com.firetv.fireglass;

import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * Shared binding and focus visuals for dock and grid tiles.
 * Uses direct view caching to achieve zero-allocation 60 FPS transitions.
 */
final class Tiles {
    static final float FOCUS_SCALE = 1.08f;
    private static final DecelerateInterpolator EASE = new DecelerateInterpolator(1.6f);

    static final class ViewHolder {
        final View tile;
        final View label;
        final View glassFocus;
        final ImageView banner;
        final ImageView icon;

        ViewHolder(View cell) {
            tile = cell.findViewById(R.id.tile);
            label = cell.findViewById(R.id.label);
            glassFocus = cell.findViewById(R.id.glass_focus);
            banner = (ImageView) cell.findViewById(R.id.banner);
            icon = (ImageView) cell.findViewById(R.id.icon);
        }
    }

    static ViewHolder getHolder(View cell) {
        ViewHolder h = (ViewHolder) cell.getTag(R.id.tile);
        if (h == null) {
            h = new ViewHolder(cell);
            cell.setTag(R.id.tile, h);
        }
        return h;
    }

    static void bind(ViewHolder h, AppInfo app) {
        ((TextView) h.label).setText(app.label);
        ((TextView) h.label).setTypeface(Fonts.outfit(h.label.getContext(), 400));
        if (app.banner != null) {
            h.banner.setImageDrawable(app.banner);
            h.banner.setVisibility(View.VISIBLE);
            h.icon.setVisibility(View.GONE);
        } else {
            h.banner.setImageDrawable(null);
            h.banner.setVisibility(View.GONE);
            h.icon.setImageDrawable(app.icon);
            h.icon.setVisibility(View.VISIBLE);
        }
    }

    static void bind(View cell, AppInfo app) {
        bind(getHolder(cell), app);
    }

    static void setFocused(ViewHolder h, boolean focused, boolean animate) {
        if (h.glassFocus != null) {
            h.glassFocus.setVisibility(focused ? View.VISIBLE : View.GONE);
        }

        float scale = focused ? FOCUS_SCALE : 1f;
        float alpha = focused ? 1f : 0f;
        h.tile.animate().cancel();
        h.label.animate().cancel();
        if (animate) {
            h.tile.animate()
                    .scaleX(scale)
                    .scaleY(scale)
                    .setDuration(120)
                    .setInterpolator(EASE)
                    .withLayer()
                    .start();
            h.label.animate()
                    .alpha(alpha)
                    .setDuration(120)
                    .withLayer()
                    .start();
        } else {
            h.tile.setScaleX(scale);
            h.tile.setScaleY(scale);
            h.label.setAlpha(alpha);
        }
    }

    static void setFocused(View cell, boolean focused, boolean animate) {
        setFocused(getHolder(cell), focused, animate);
    }

    private Tiles() {}
}
