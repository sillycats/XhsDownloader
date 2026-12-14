package com.xhs.downloader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 在 Activity 之间传递已解析的笔记（避免 Intent 大数据触发 Binder 限制）。 */
final class Session {

    static final class Entry {
        final Note note;
        final String rawJson;
        final String sourceUrl;

        Entry(Note note, String rawJson, String sourceUrl) {
            this.note = note;
            this.rawJson = rawJson;
            this.sourceUrl = sourceUrl == null ? "" : sourceUrl;
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final List<PreviewItems.Item> VIEWER_ITEMS = new ArrayList<>();
    private static final Set<String> DESELECTED = new HashSet<>();

    private Session() {
    }

    static synchronized void set(List<Entry> entries) {
        ENTRIES.clear();
        DESELECTED.clear();
        if (entries != null) {
            ENTRIES.addAll(entries);
        }
    }

    /** 默认全部选中，只记录被取消的项，重建界面后选择状态仍保持一致。 */
    static synchronized boolean isSelected(String key) {
        return !DESELECTED.contains(key);
    }

    static synchronized void setSelected(String key, boolean selected) {
        if (selected) {
            DESELECTED.remove(key);
        } else {
            DESELECTED.add(key);
        }
    }

    /** 预览页打开查看器时固定一份媒体快照，避免后台重新解析后序号错位。 */
    static synchronized void setViewerItems(List<PreviewItems.Item> items) {
        VIEWER_ITEMS.clear();
        if (items != null) {
            VIEWER_ITEMS.addAll(items);
        }
    }

    static synchronized List<PreviewItems.Item> viewerItems() {
        return new ArrayList<>(VIEWER_ITEMS);
    }

    static synchronized List<Entry> entries() {
        return Collections.unmodifiableList(new ArrayList<>(ENTRIES));
    }

    static synchronized void clear() {
        ENTRIES.clear();
        VIEWER_ITEMS.clear();
        DESELECTED.clear();
    }
}
