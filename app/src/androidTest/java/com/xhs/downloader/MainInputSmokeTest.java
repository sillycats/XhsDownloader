package com.xhs.downloader;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.View;
import android.widget.EditText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

/** 设备端验证主界面「粘贴 / 清空」按钮。 */
@RunWith(AndroidJUnit4.class)
public class MainInputSmokeTest {

    @Test
    public void pasteAndClearButtonsWork() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        ClipboardManager manager = context.getSystemService(ClipboardManager.class);
        manager.setPrimaryClip(ClipData.newPlainText(
                "xhs-link", "测试链接 https://www.xiaohongshu.com/explore/abc"));

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                View paste = activity.findViewById(R.id.btnPaste);
                View clear = activity.findViewById(R.id.btnClear);
                EditText input = activity.findViewById(R.id.input);
                assertEquals(View.VISIBLE, paste.getVisibility());
                assertEquals(View.VISIBLE, clear.getVisibility());

                paste.performClick();
                assertEquals("测试链接 https://www.xiaohongshu.com/explore/abc",
                        input.getText().toString());

                clear.performClick();
                assertEquals("", input.getText().toString());

                // 剪贴板为空（仅空白）时不应覆盖已有内容。
                manager.setPrimaryClip(ClipData.newPlainText("empty", "   "));
                input.setText("保留");
                paste.performClick();
                assertEquals("保留", input.getText().toString());
            });
        }
    }
}
