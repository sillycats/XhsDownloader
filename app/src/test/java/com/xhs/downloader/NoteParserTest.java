package com.xhs.downloader;

import org.json.JSONObject;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** 用 Python 版真实抓取结果验证 Android 端解析逻辑。 */
public class NoteParserTest {

    private JSONObject load(String name) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(name)) {
            assertNotNull("缺少测试样本：" + name, in);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            return new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    private String kindList(Note note) {
        StringBuilder sb = new StringBuilder();
        for (Note.Media media : note.media) {
            sb.append(media.kind).append(' ').append(media.filename).append('\n');
        }
        return sb.toString();
    }

    @Test
    public void parsesVideoNote() throws Exception {
        Note note = NoteParser.parse(load("video.json"), "");
        assertEquals("video", note.type);
        assertEquals("视频", note.typeLabel());
        assertEquals("6b154cd10000000029012360", note.noteId);
        assertFalse(note.title.isEmpty());
        assertTrue(kindList(note), kindList(note).contains("video video.mp4"));
        assertTrue(kindList(note), kindList(note).contains("cover cover"));

        Note.Media video = note.media.get(0);
        assertEquals("video", video.kind);
        assertFalse(video.urls.isEmpty());
        assertTrue(video.urls.get(0).startsWith("http"));
        assertFalse(note.publishTimeText().isEmpty());
    }

    @Test
    public void parsesAlbumNote() throws Exception {
        Note note = NoteParser.parse(load("album.json"), "");
        assertEquals("album", note.type);
        assertEquals(3, note.media.size());
        assertEquals("images/01.jpg", note.media.get(0).filename);
        assertEquals("images/02.jpg", note.media.get(1).filename);
        assertEquals("images/03.jpg", note.media.get(2).filename);
        for (Note.Media media : note.media) {
            assertEquals("image", media.kind);
            assertFalse(media.urls.isEmpty());
        }
    }

    @Test
    public void parsesLiveNote() throws Exception {
        Note note = NoteParser.parse(load("live.json"), "");
        assertEquals("live", note.type);
        assertEquals("实况图", note.typeLabel());
        assertEquals(2, note.media.size());
        assertEquals("image", note.media.get(0).kind);
        assertEquals("images/01.jpg", note.media.get(0).filename);
        assertEquals("live_video", note.media.get(1).kind);
        assertEquals("images/01_live.mp4", note.media.get(1).filename);
        assertFalse(note.media.get(1).urls.isEmpty());
        assertTrue(note.media.get(1).urls.get(0).startsWith("http"));
    }

    @Test
    public void quotesPathsLikePython() {
        assertEquals("spectrum/1040g%200k", NoteParser.quotePath("spectrum/1040g 0k"));
        assertEquals("a/b-c_d.e~f", NoteParser.quotePath("a/b-c_d.e~f"));
    }
}
