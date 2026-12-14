package com.xhs.downloader;

/** Cookie 弹窗滚动区域的尺寸计算：随内容自适应，但不超过屏幕允许的高度。 */
final class CookieDialogSizing {

    private CookieDialogSizing() {
    }

    static int maxScrollHeight(int screenHeightPx, float density) {
        int reserved = Math.round(300 * density);
        int minimum = Math.round(140 * density);
        int max = Math.min(Math.round(screenHeightPx * 0.55f), screenHeightPx - reserved);
        return Math.max(max, minimum);
    }

    static int scrollHeight(int bodyHeightPx, int screenHeightPx, float density) {
        int height = Math.min(bodyHeightPx, maxScrollHeight(screenHeightPx, density));
        return Math.max(1, height);
    }
}
