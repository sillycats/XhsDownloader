package com.xhs.downloader;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ShareLinkTest {

    @Test
    public void extractsUrlFromShareText() {
        String text = "京轨时刻 发布了一篇小红书笔记，快来看吧！ http://xhslink.com/o/8PkGCH285Sa，"
                + "复制本条信息，打开【小红书】App查看精彩内容！";
        assertEquals("http://xhslink.com/o/8PkGCH285Sa", ShareLink.extractShareUrl(text));
        assertTrue(ShareLink.isShortUrl("http://xhslink.com/o/8PkGCH285Sa"));
    }

    @Test
    public void extractsBareUrlWithoutScheme() {
        String url = ShareLink.extractShareUrl("看看这个 xhslink.com/o/abc123 很不错");
        assertEquals("https://xhslink.com/o/abc123", url);
    }

    @Test
    public void parsesNoteUrlWithToken() throws Exception {
        String url = "https://www.xiaohongshu.com/explore/6aedf887000000002a0120d5"
                + "?xsec_token=CBoaSBUkbjXX4RdL9LR75NqWlf0Fbnd0nYIbwyjg1-AT4%3D&xsec_source=pc_share";
        ShareLink.Resolved resolved = ShareLink.resolve(url, 5000);
        assertEquals("6aedf887000000002a0120d5", resolved.noteId);
        assertTrue(resolved.noteUrl.contains("xsec_token="));
        assertFalse(resolved.xsecToken.isEmpty());
    }

    @Test
    public void resolvesLoginRedirectPath() {
        String redirect = "https://www.xiaohongshu.com/login?redirectPath="
                + "http%3A%2F%2Fwww.xiaohongshu.com%2Fdiscovery%2Fitem%2F6aedf887000000002a0120d5"
                + "%3Fxsec_token%3DCBoaSBUkbjXX4RdL9LR75NqWlf0Fbnd0nYIbwyjg1-AT4%253D";
        ShareLink.NoteInfo info = ShareLink.noteFromRedirect(redirect, 0);
        assertTrue(info != null);
        assertEquals("6aedf887000000002a0120d5", info.noteId);
        assertFalse(info.xsecToken.isEmpty());
    }

    @Test
    public void parsesProfileUrl() throws Exception {
        String url = "https://www.xiaohongshu.com/user/profile/5ff3f6a1000000000101e6c4"
                + "?xsec_token=ABC%3D&xsec_source=pc_share";
        assertTrue(ShareLink.isProfileUrl(url));
        ShareLink.Resolved resolved = ShareLink.resolve(url, 5000);
        assertEquals(ShareLink.TYPE_PROFILE, resolved.type);
        assertEquals("5ff3f6a1000000000101e6c4", resolved.userId);
        assertEquals("ABC=", resolved.xsecToken);
    }

    @Test
    public void resolvesProfileRedirectPath() {
        String redirect = "https://www.xiaohongshu.com/login?redirectPath="
                + "http%3A%2F%2Fwww.xiaohongshu.com%2Fuser%2Fprofile%2F5ff3f6a1000000000101e6c4"
                + "%3Fxsec_token%3DABC%253D";
        ShareLink.NoteInfo info = ShareLink.noteFromRedirect(redirect, 0);
        assertTrue(info != null);
        assertTrue(info.profile);
        assertEquals("5ff3f6a1000000000101e6c4", info.userId);
        assertFalse(info.xsecToken.isEmpty());
    }

    @Test
    public void rejectsUnknownHost() {
        assertEquals("", ShareLink.extractShareUrl("https://example.com/a"));
    }
}
