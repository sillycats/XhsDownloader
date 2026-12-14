package com.xhs.downloader;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** 主题模式（跟随系统 / 夜间 / 白天）的保存与应用。 */
final class ThemeManager {

    static final String MODE_SYSTEM = "system";
    static final String MODE_NIGHT = "night";
    static final String MODE_LIGHT = "light";

    static final String[] LABELS = {"跟随系统", "夜间模式", "白天模式"};
    static final String[] VALUES = {MODE_SYSTEM, MODE_NIGHT, MODE_LIGHT};

    private static final String PREFS = "xhs_settings";
    private static final String KEY_MODE = "theme_mode";

    private ThemeManager() {
    }

    static String getMode(Context context) {
        String mode = prefs(context).getString(KEY_MODE, MODE_SYSTEM);
        return mode == null ? MODE_SYSTEM : mode;
    }

    static void setMode(Context context, String mode) {
        prefs(context).edit().putString(KEY_MODE, mode).apply();
        AppCompatDelegate.setDefaultNightMode(toNightMode(mode));
    }

    /** 在任何 Activity 创建前调用，恢复上次选择。 */
    static void applySaved(Context context) {
        AppCompatDelegate.setDefaultNightMode(toNightMode(getMode(context)));
    }

    static int toNightMode(String mode) {
        switch (mode == null ? "" : mode) {
            case MODE_NIGHT:
                return AppCompatDelegate.MODE_NIGHT_YES;
            case MODE_LIGHT:
                return AppCompatDelegate.MODE_NIGHT_NO;
            default:
                return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }

    static int indexOf(String mode) {
        for (int i = 0; i < VALUES.length; i++) {
            if (VALUES[i].equals(mode)) {
                return i;
            }
        }
        return 0;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
