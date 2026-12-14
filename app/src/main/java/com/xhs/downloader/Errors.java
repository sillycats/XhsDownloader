package com.xhs.downloader;

import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Locale;

import javax.net.ssl.SSLException;

/** 把底层异常统一转换成用户能看懂的提示。 */
final class Errors {

    private Errors() {
    }

    static String friendly(Throwable throwable) {
        if (throwable == null) {
            return "操作失败，请重试。";
        }
        if (throwable instanceof SocketTimeoutException) {
            return "网络连接超时，请检查网络后重试。";
        }
        if (throwable instanceof UnknownHostException) {
            return "网络不可用或无法解析服务器地址，请检查网络后重试。";
        }
        if (throwable instanceof SSLException) {
            return "安全连接失败，请检查网络或代理设置后重试。";
        }
        String message = throwable.getMessage();
        if (isNoSpace(message)) {
            return "手机存储空间不足，请清理后重试。";
        }
        if (message != null && !message.trim().isEmpty()) {
            return message;
        }
        return "操作失败，请重试。";
    }

    static boolean isNoSpace(Throwable throwable) {
        return throwable != null && isNoSpace(throwable.getMessage());
    }

    static boolean isNoSpace(String message) {
        if (message == null) {
            return false;
        }
        String value = message.toLowerCase(Locale.ROOT);
        return value.contains("enospc")
                || value.contains("no space left")
                || value.contains("not enough space")
                || message.contains("存储空间不足");
    }
}
