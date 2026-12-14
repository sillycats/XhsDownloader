package com.xhs.downloader;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** 验证主页分页数据的解析与按 ID 去重追加。 */
public class ProfilePageTest {

    private static final String PAGE_ONE = "["
            + "{\"id\":\"a1\",\"title\":\"第一条\",\"cover\":\"https://img/a1.jpg\","
            + "\"type\":\"video\",\"xsecToken\":\"token1\"},"
            + "{\"id\":\"a2\",\"title\":\"\",\"cover\":\"\",\"type\":\"normal\",\"xsecToken\":\"\"}"
            + "]";

    private static final String PAGE_TWO = "["
            + "{\"id\":\"a2\",\"title\":\"重复项\",\"cover\":\"\",\"type\":\"normal\",\"xsecToken\":\"\"},"
            + "{\"id\":\"a3\",\"title\":\"第三条\",\"cover\":\"https://img/a3.jpg\","
            + "\"type\":\"normal\",\"xsecToken\":\"token3\"}"
            + "]";

    @Test
    public void parsesProfileItems() throws Exception {
        List<ProfilePage.Note> notes = ProfilePage.parse(PAGE_ONE);
        assertEquals(2, notes.size());
        assertEquals("a1", notes.get(0).id);
        assertEquals("第一条", notes.get(0).title);
        assertEquals("video", notes.get(0).type);
        assertEquals("token1", notes.get(0).xsecToken);
        assertEquals("无标题笔记", notes.get(1).displayTitle());
    }

    @Test
    public void appendsOnlyNewNotes() throws Exception {
        List<ProfilePage.Note> notes = new ArrayList<>(ProfilePage.parse(PAGE_ONE));
        int added = ProfilePage.appendNew(notes, ProfilePage.parse(PAGE_TWO));
        assertEquals(1, added);
        assertEquals(3, notes.size());
        assertEquals("a3", notes.get(2).id);
        // 重复项保留第一次出现的数据，不被后一页覆盖。
        assertEquals("无标题笔记", notes.get(1).displayTitle());
    }

    @Test
    public void reportsNoNewNotesWhenPageRepeats() throws Exception {
        List<ProfilePage.Note> notes = new ArrayList<>(ProfilePage.parse(PAGE_ONE));
        int added = ProfilePage.appendNew(notes, ProfilePage.parse(PAGE_ONE));
        assertEquals(0, added);
        assertEquals(2, notes.size());
        assertTrue(notes.get(0).displayTitle().contains("第一条"));
    }
}
