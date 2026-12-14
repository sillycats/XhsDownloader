package com.xhs.downloader;

import org.json.JSONObject;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** 验证预览列表从解析结果展开后的媒体类型、封面和实况关联。 */
public class PreviewItemsTest {

    private Note note(String name) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(name)) {
            assertNotNull("缺少测试样本：" + name, in);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            JSONObject json = new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
            return NoteParser.parse(json, "");
        }
    }

    private List<PreviewItems.Item> items(String name) throws Exception {
        Note note = note(name);
        return PreviewItems.from(
                Collections.singletonList(new Session.Entry(note, "{}", "")));
    }

    @Test
    public void expandsAlbumToImageItems() throws Exception {
        List<PreviewItems.Item> items = items("album.json");
        assertEquals(3, items.size());
        for (PreviewItems.Item item : items) {
            assertEquals(PreviewItems.KIND_IMAGE, item.kind);
            assertTrue(item.thumbUrl.startsWith("http"));
            assertFalse(item.live);
            assertEquals(1, item.media.size());
            assertTrue(item.key.contains("|image|"));
        }
    }

    @Test
    public void videoUsesCoverAsThumbnail() throws Exception {
        List<PreviewItems.Item> items = items("video.json");
        assertEquals(1, items.size());
        PreviewItems.Item item = items.get(0);
        assertEquals(PreviewItems.KIND_VIDEO, item.kind);
        assertTrue(item.thumbUrl.startsWith("http"));
        assertFalse(item.videoUrls.isEmpty());
        // 视频项包含视频本体和封面，取消勾选时两项一起跳过。
        assertEquals(2, item.media.size());
        assertTrue(item.key.endsWith("|video"));
    }

    @Test
    public void liveImageKeepsLiveVideo() throws Exception {
        List<PreviewItems.Item> items = items("live.json");
        assertEquals(1, items.size());
        PreviewItems.Item item = items.get(0);
        assertEquals(PreviewItems.KIND_IMAGE, item.kind);
        assertTrue(item.live);
        assertFalse(item.videoUrls.isEmpty());
        assertTrue(item.label.contains("实况"));
        // 实况作为整体项：图片 + 实况视频。
        assertEquals(2, item.media.size());
        assertEquals("image", item.media.get(0).kind);
        assertEquals("live_video", item.media.get(1).kind);
    }
}
