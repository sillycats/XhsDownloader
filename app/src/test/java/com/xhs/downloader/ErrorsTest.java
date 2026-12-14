package com.xhs.downloader;

import org.junit.Test;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** 网络/存储异常的友好提示映射。 */
public class ErrorsTest {

    @Test
    public void timeoutHasFriendlyMessage() {
        assertEquals("网络连接超时，请检查网络后重试。",
                Errors.friendly(new SocketTimeoutException("timeout")));
    }

    @Test
    public void unknownHostHasFriendlyMessage() {
        assertEquals("网络不可用或无法解析服务器地址，请检查网络后重试。",
                Errors.friendly(new UnknownHostException("bad host")));
    }

    @Test
    public void noSpaceIsDetected() {
        assertTrue(Errors.isNoSpace(new IOException("write failed: ENOSPC (No space left on device)")));
        assertEquals("手机存储空间不足，请清理后重试。",
                Errors.friendly(new IOException("ENOSPC")));
    }

    @Test
    public void keepsExistingMessageOrFallsBack() {
        assertEquals("HTTP 403", Errors.friendly(new IOException("HTTP 403")));
        assertEquals("操作失败，请重试。", Errors.friendly(new IOException()));
    }
}
