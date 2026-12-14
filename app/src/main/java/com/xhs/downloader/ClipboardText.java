package com.xhs.downloader;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;

/** 复制文本到系统剪贴板的轻量封装，统一处理空内容与系统服务不可用。 */
final class ClipboardText {

    private ClipboardText() {
    }

    /**
     * 写入剪贴板。
     *
     * @return 写入成功返回 true；内容为空或剪贴板不可用时返回 false。
     */
    static boolean copy(Context context, CharSequence label, String text) {
        if (context == null || text == null || text.trim().isEmpty()) {
            return false;
        }
        ClipboardManager manager =
                (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager == null) {
            return false;
        }
        try {
            manager.setPrimaryClip(ClipData.newPlainText(label, text));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
