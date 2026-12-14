package com.xhs.downloader;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** 预览勾选统计、全选/取消全选，以及实况图作为整体项的处理。 */
public class PreviewSelectionTest {

    @Before
    public void setUp() {
        Session.clear();
    }

    @After
    public void tearDown() {
        Session.clear();
    }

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

    private List<Session.Entry> entries(String... names) throws Exception {
        List<Session.Entry> entries = new ArrayList<>();
        for (String name : names) {
            Note note = note(name);
            entries.add(new Session.Entry(note, "{}", ""));
        }
        Session.set(entries);
        return entries;
    }

    @Test
    public void defaultsToAllSelectedAndSupportsToggleAll() throws Exception {
        List<PreviewItems.Item> items = PreviewItems.from(entries("album.json"));
        assertEquals(3, PreviewSelection.selectedCount(items));
        assertTrue(PreviewSelection.allSelected(items));

        items.get(1).setSelected(false);
        assertEquals(2, PreviewSelection.selectedCount(items));
        assertFalse(PreviewSelection.allSelected(items));

        for (PreviewItems.Item item : items) {
            item.setSelected(false);
        }
        assertEquals(0, PreviewSelection.selectedCount(items));

        for (PreviewItems.Item item : items) {
            item.setSelected(true);
        }
        assertTrue(PreviewSelection.allSelected(items));
    }

    @Test
    public void selectedMediaKeepsOnlyCheckedImages() throws Exception {
        List<PreviewItems.Item> items = PreviewItems.from(entries("album.json"));
        items.get(0).setSelected(false);
        items.get(2).setSelected(false);

        Map<Integer, List<Note.Media>> selected = PreviewSelection.mediaByNote(items);
        assertEquals(1, selected.size());
        assertEquals(1, selected.get(0).size());
        assertEquals("image", selected.get(0).get(0).kind);
    }

    @Test
    public void livePhotoIsOneItemWithImageAndVideo() throws Exception {
        List<PreviewItems.Item> items = PreviewItems.from(entries("live.json"));
        assertEquals(1, items.size());
        PreviewItems.Item item = items.get(0);
        assertEquals(2, item.media.size());

        Map<Integer, List<Note.Media>> selected = PreviewSelection.mediaByNote(items);
        List<Note.Media> media = selected.get(0);
        assertNotNull(media);
        assertEquals(2, media.size());
        assertEquals(Arrays.asList("image", "live_video"),
                Arrays.asList(media.get(0).kind, media.get(1).kind));
    }

    @Test
    public void multiNoteSelectionGroupsByNoteIndex() throws Exception {
        List<PreviewItems.Item> items = PreviewItems.from(entries("album.json", "live.json"));
        assertEquals(4, items.size());
        // 只保留实况笔记这一项。
        items.get(0).setSelected(false);
        items.get(1).setSelected(false);
        items.get(2).setSelected(false);

        Map<Integer, List<Note.Media>> selected = PreviewSelection.mediaByNote(items);
        assertEquals(1, selected.size());
        assertEquals(2, selected.get(1).size());
    }
}
