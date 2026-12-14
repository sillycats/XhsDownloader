package com.xhs.downloader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 用户主页笔记列表的解析与分页合并（保持 ID 去重）。 */
final class ProfilePage {

    static final class Note {
        final String id;
        final String title;
        final String cover;
        final String type;
        final String xsecToken;
        boolean checked;

        Note(String id, String title, String cover, String type, String xsecToken) {
            this.id = id;
            this.title = title;
            this.cover = cover;
            this.type = type;
            this.xsecToken = xsecToken;
        }

        String displayTitle() {
            String value = title == null ? "" : title.trim();
            return value.isEmpty() ? "无标题笔记" : value;
        }
    }

    private ProfilePage() {
    }

    static List<Note> parse(String json) throws Exception {
        List<Note> notes = new ArrayList<>();
        JSONArray array = new JSONArray(json);
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) {
                continue;
            }
            String id = item.optString("id", "");
            if (id.isEmpty()) {
                continue;
            }
            notes.add(new Note(
                    id,
                    item.optString("title", ""),
                    item.optString("cover", ""),
                    item.optString("type", ""),
                    item.optString("xsecToken", "")));
        }
        return notes;
    }

    /** 把新一页按 ID 去重追加到已有列表，返回实际新增数量。 */
    static int appendNew(List<Note> target, List<Note> incoming) {
        Set<String> ids = new HashSet<>();
        for (Note note : target) {
            ids.add(note.id);
        }
        int added = 0;
        for (Note note : incoming) {
            if (note.id == null || note.id.isEmpty() || ids.contains(note.id)) {
                continue;
            }
            ids.add(note.id);
            target.add(note);
            added++;
        }
        return added;
    }
}
