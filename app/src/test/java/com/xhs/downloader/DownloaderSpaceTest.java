package com.xhs.downloader;

import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** 下载前的剩余空间检查。 */
public class DownloaderSpaceTest {

    @Test
    public void rejectsWhenFreeSpaceIsTooLow() {
        try {
            Downloader.ensureFreeSpace(1024 * 1024);
            fail("空间不足时应抛出 IOException");
        } catch (IOException e) {
            assertTrue(e.getMessage().contains("存储空间不足"));
        }
    }

    @Test
    public void acceptsWhenFreeSpaceIsEnough() throws Exception {
        Downloader.ensureFreeSpace(200L * 1024 * 1024);
    }

    @Test
    public void onlyRetriesTransientFailures() {
        assertFalse(Downloader.isRetryable("下载 x 失败：HTTP 404"));
        assertTrue(Downloader.isRetryable("下载 x 失败：HTTP 500"));
        assertTrue(Downloader.isRetryable("Connection reset"));
        assertFalse(Downloader.isRetryable("服务器返回了 HTML 页面，可能被拦截"));
        assertFalse(Downloader.isRetryable("手机存储空间不足"));
    }
}
