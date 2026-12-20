package io.github.x0wlx.vivorecentsclean;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    public static final String PREFS_NAME = "vivo_recents_clean_prefs";
    public static final String KEY_HIDE_ARROW = "hide_label_arrow";
    public static final String KEY_HIDE_CLEAR_ALL = "hide_clear_all";

    public static final boolean DEFAULT_HIDE_ARROW = true;
    public static final boolean DEFAULT_HIDE_CLEAR_ALL = true;

    public static final class PrefsResult {
        public final SharedPreferences prefs;
        public final boolean worldReadable;

        public PrefsResult(SharedPreferences prefs, boolean worldReadable) {
            this.prefs = prefs;
            this.worldReadable = worldReadable;
        }
    }

    @SuppressWarnings("deprecation")
    @SuppressLint("WorldReadableFiles")
    public static PrefsResult open(Context context) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE);
            return new PrefsResult(prefs, true);
        } catch (SecurityException ignored) {
            // 模块尚未在 LSPosed 激活时回退到 MODE_PRIVATE，防止界面崩溃
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            return new PrefsResult(prefs, false);
        }
    }

    private Prefs() {}
}
