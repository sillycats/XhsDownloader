package com.xhs.downloader;

import android.graphics.Rect;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** 设备端验证底部信息区块、动态版本号与可滚动性（源码内不含作者邮箱）。 */
@RunWith(AndroidJUnit4.class)
public class MainFooterSmokeTest {

    @Test
    public void footerShowsVersionAndCanScrollIntoView() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                TextView version = activity.findViewById(R.id.footerVersion);
                TextView contact = activity.findViewById(R.id.footerContact);
                assertNotNull(activity.findViewById(R.id.footerCard));
                assertEquals("版本：" + BuildConfig.VERSION_NAME
                                + "（" + BuildConfig.VERSION_CODE + "）",
                        version.getText().toString());
                assertEquals("项目仓库：github.com/sillycats/XhsDownloader",
                        contact.getText().toString());
                assertEquals(View.VISIBLE, activity.findViewById(R.id.btnParse).getVisibility());
                ScrollView scroll = activity.findViewById(R.id.mainScroll);
                scroll.fullScroll(View.FOCUS_DOWN);
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> {
                View footer = activity.findViewById(R.id.footerCard);
                Rect rect = new Rect();
                assertTrue(footer.getGlobalVisibleRect(rect));
                assertTrue(rect.height() > 0);
            });
        }
    }
}
