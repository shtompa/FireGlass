package com.firetv.fireglass;

import android.content.Context;
import android.graphics.Typeface;
import android.util.SparseArray;

/**
 * Typography helper backported for Fire OS 5.2.9.5 (Android 5.1.1 / API 22).
 * Avoids Typeface.Builder (which crashed on pre-Android 8.0 devices).
 */
final class Fonts {
    private static final SparseArray<Typeface> CACHE = new SparseArray<>();
    private static Typeface baseTypeface = null;

    static Typeface outfit(Context context, int weight) {
        Typeface t = CACHE.get(weight);
        if (t == null) {
            if (baseTypeface == null) {
                try {
                    baseTypeface = Typeface.createFromAsset(context.getAssets(), "fonts/Outfit.ttf");
                } catch (Exception e) {
                    baseTypeface = Typeface.SANS_SERIF;
                }
            }
            int style = (weight >= 600) ? Typeface.BOLD : Typeface.NORMAL;
            t = Typeface.create(baseTypeface, style);
            CACHE.put(weight, t);
        }
        return t;
    }

    static Typeface regular(Context context) {
        return outfit(context, 400);
    }

    static Typeface medium(Context context) {
        return outfit(context, 600);
    }

    static Typeface bold(Context context) {
        return outfit(context, 700);
    }

    private Fonts() {}
}
