package com.xhs.downloader;

import android.content.Context;

import androidx.core.content.ContextCompat;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

/** 在设备上验证夜间/白天资源切换与选择保存。 */
@RunWith(AndroidJUnit4.class)
public class ThemeSmokeTest {

    @Test
    public void nightAndDayUseDifferentColors() {
        Context context = ApplicationProvider.getApplicationContext();
        String original = ThemeManager.getMode(context);
        try {
            ThemeManager.setMode(context, ThemeManager.MODE_NIGHT);
            assertEquals(ThemeManager.MODE_NIGHT, ThemeManager.getMode(context));
            try (ActivityScenario<MainActivity> scenario =
                         ActivityScenario.launch(MainActivity.class)) {
                scenario.onActivity(activity -> assertEquals(
                        0xFF121212, ContextCompat.getColor(activity, R.color.page_bg)));
            }

            ThemeManager.setMode(context, ThemeManager.MODE_LIGHT);
            assertEquals(ThemeManager.MODE_LIGHT, ThemeManager.getMode(context));
            try (ActivityScenario<MainActivity> scenario =
                         ActivityScenario.launch(MainActivity.class)) {
                scenario.onActivity(activity -> assertEquals(
                        0xFFFFF8F8, ContextCompat.getColor(activity, R.color.page_bg)));
            }
        } finally {
            ThemeManager.setMode(context, original);
        }
    }
}
