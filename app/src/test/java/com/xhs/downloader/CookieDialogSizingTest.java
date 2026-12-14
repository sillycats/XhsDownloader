package com.xhs.downloader;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** 长 Cookie 时弹窗滚动区域应封顶，短内容时保持自适应。 */
public class CookieDialogSizingTest {

    @Test
    public void capsLongContentOnTallScreen() {
        int screen = 2400;
        int max = CookieDialogSizing.maxScrollHeight(screen, 3f);
        assertEquals(1320, max);
        assertEquals(max, CookieDialogSizing.scrollHeight(8000, screen, 3f));
    }

    @Test
    public void keepsContentHeightWhenShort() {
        assertEquals(400, CookieDialogSizing.scrollHeight(400, 2400, 3f));
    }

    @Test
    public void smallScreenStillKeepsUsableArea() {
        int max = CookieDialogSizing.maxScrollHeight(960, 2f);
        assertEquals(360, max);
        assertTrue(max >= 280);
        assertEquals(max, CookieDialogSizing.scrollHeight(5000, 960, 2f));
    }

    @Test
    public void neverReturnsNonPositiveHeight() {
        assertTrue(CookieDialogSizing.scrollHeight(0, 480, 2f) > 0);
    }
}
