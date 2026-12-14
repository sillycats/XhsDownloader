package com.xhs.downloader;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** 三种主题选项与 AppCompat 夜间模式的映射。 */
public class ThemeManagerTest {

    @Test
    public void mapsFollowSystem() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                ThemeManager.toNightMode(ThemeManager.MODE_SYSTEM));
    }

    @Test
    public void mapsNightAndLight() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES,
                ThemeManager.toNightMode(ThemeManager.MODE_NIGHT));
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO,
                ThemeManager.toNightMode(ThemeManager.MODE_LIGHT));
    }

    @Test
    public void unknownModeFallsBackToSystem() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                ThemeManager.toNightMode("unknown"));
        assertEquals(0, ThemeManager.indexOf("unknown"));
        assertEquals(1, ThemeManager.indexOf(ThemeManager.MODE_NIGHT));
    }
}
