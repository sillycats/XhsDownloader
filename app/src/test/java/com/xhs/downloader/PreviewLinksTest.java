package com.xhs.downloader;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** 复制链接功能的纯 JVM 测试：媒体取舍、实况图配对、批量去重与勾选过滤。 */
public class PreviewLinksTest {

    private static PreviewItems.Item item(String kind, List<String> imageUrls, List<String> videoUrls,
                                         boolean live, List<Note.Media> media, String key) {
        return new PreviewItems.Item(0, "测试笔记", kind, "", imageUrls, videoUrls,
                live, "图片 01", media, key);
    }

    private static Note.Media media(String kind, String... urls) {
        return new Note.Media(kind, "file", Arrays.asList(urls), 1, kind);
    }

    @Test
    public void videoCopiesVideoUrlOnly() {
        PreviewItems.Item video = item(PreviewItems.KIND_VIDEO,
                Collections.singletonList("https://cdn/cover.jpg"),
                Arrays.asList("https://cdn/video.mp4", "https://backup/video.mp4"),
                false,
                Arrays.asList(media("video", "https://cdn/video.mp4"),
                        media("cover", "https://cdn/cover.jpg")),
                "video|video");

        assertEquals(Collections.singletonList("https://cdn/video.mp4"), PreviewLinks.of(video));
        assertEquals("https://cdn/video.mp4", PreviewLinks.textOf(video));
    }

    @Test
    public void imageCopiesPrimaryUrl() {
        PreviewItems.Item image = item(PreviewItems.KIND_IMAGE,
                Arrays.asList("https://cdn/01.jpg", "https://backup/01.jpg"),
                null, false, Collections.singletonList(media("image", "https://cdn/01.jpg")),
                "note|image|1");

        assertEquals(Collections.singletonList("https://cdn/01.jpg"), PreviewLinks.of(image));
    }

    @Test
    public void liveCopiesImageThenLiveVideo() {
        PreviewItems.Item live = item(PreviewItems.KIND_IMAGE,
                Collections.singletonList("https://cdn/01.jpg"),
                Collections.singletonList("https://cdn/01_live.mp4"),
                true,
                Arrays.asList(media("image", "https://cdn/01.jpg"),
                        media("live_video", "https://cdn/01_live.mp4")),
                "note|image|1");

        assertEquals(Arrays.asList("https://cdn/01.jpg", "https://cdn/01_live.mp4"),
                PreviewLinks.of(live));
        assertEquals("https://cdn/01.jpg\nhttps://cdn/01_live.mp4", PreviewLinks.textOf(live));
    }

    @Test
    public void batchTextDedupesAndKeepsOrder() {
        PreviewItems.Item first = item(PreviewItems.KIND_IMAGE,
                Collections.singletonList("https://cdn/01.jpg"), null, false, null, "n|image|1");
        PreviewItems.Item second = item(PreviewItems.KIND_IMAGE,
                Collections.singletonList("https://cdn/02.jpg"), null, false, null, "n|image|2");
        PreviewItems.Item duplicate = item(PreviewItems.KIND_COVER,
                Collections.singletonList("https://cdn/01.jpg"), null, false, null, "n|cover|1");

        List<PreviewItems.Item> items = Arrays.asList(first, second, duplicate);

        assertEquals(2, PreviewLinks.countOf(items));
        assertEquals("https://cdn/01.jpg\nhttps://cdn/02.jpg", PreviewLinks.textOf(items));
    }

    @Test
    public void selectedFiltersUncheckedItems() {
        PreviewItems.Item first = item(PreviewItems.KIND_IMAGE,
                Collections.singletonList("https://cdn/01.jpg"), null, false, null, "filter|image|1");
        PreviewItems.Item second = item(PreviewItems.KIND_IMAGE,
                Collections.singletonList("https://cdn/02.jpg"), null, false, null, "filter|image|2");
        Session.setSelected("filter|image|2", false);
        try {
            List<PreviewItems.Item> chosen = PreviewLinks.selected(Arrays.asList(first, second));
            assertEquals(1, chosen.size());
            assertEquals("https://cdn/01.jpg", PreviewLinks.textOf(chosen));
        } finally {
            Session.setSelected("filter|image|2", true);
        }
    }

    @Test
    public void otherMediaKindsFallBackToTheirOwnUrl() {
        // 音频等新增媒体类型即使没有缩略图，也能复制到它自己的地址。
        PreviewItems.Item audio = item(PreviewItems.KIND_IMAGE, null, null, false,
                Arrays.asList(media("audio", "https://cdn/audio.m4a")), "audio|1");

        assertEquals(Collections.singletonList("https://cdn/audio.m4a"), PreviewLinks.of(audio));
    }

    @Test
    public void blankItemsProduceEmptyText() {
        PreviewItems.Item empty = item(PreviewItems.KIND_IMAGE, null, null, false, null, "empty|1");

        assertTrue(PreviewLinks.textOf(empty).isEmpty());
        assertTrue(PreviewLinks.textOf(new ArrayList<>()).isEmpty());
        assertEquals(0, PreviewLinks.countOf(new ArrayList<>()));
    }
}
