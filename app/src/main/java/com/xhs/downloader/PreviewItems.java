package com.xhs.downloader;

import java.util.ArrayList;
import java.util.List;

/** 把解析后的笔记展开成预览/浏览用的扁平媒体列表。 */
final class PreviewItems {

    static final String KIND_IMAGE = "image";
    static final String KIND_VIDEO = "video";
    static final String KIND_COVER = "cover";

    static final class Item {
        final int noteIndex;
        final String noteTitle;
        final String kind;
        final String thumbUrl;
        final List<String> imageUrls;
        final List<String> videoUrls;
        final boolean live;
        final String label;
        /** 选择时按整个项处理：实况图会同时包含图片与实况视频。 */
        final List<Note.Media> media;
        final String key;

        Item(int noteIndex, String noteTitle, String kind, String thumbUrl,
             List<String> imageUrls, List<String> videoUrls, boolean live, String label,
             List<Note.Media> media, String key) {
            this.noteIndex = noteIndex;
            this.noteTitle = noteTitle;
            this.kind = kind;
            this.thumbUrl = thumbUrl == null ? "" : thumbUrl;
            this.imageUrls = imageUrls == null ? new ArrayList<>() : imageUrls;
            this.videoUrls = videoUrls == null ? new ArrayList<>() : videoUrls;
            this.live = live;
            this.label = label;
            this.media = media == null ? new ArrayList<>() : media;
            this.key = key;
        }

        boolean isSelected() {
            return Session.isSelected(key);
        }

        void setSelected(boolean selected) {
            Session.setSelected(key, selected);
        }
    }

    private PreviewItems() {
    }

    static List<Item> from(List<Session.Entry> entries) {
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            Note note = entries.get(i).note;
            String title = note.displayTitle();
            String noteKey = note.noteId == null || note.noteId.isEmpty() ? "n" + i : note.noteId;
            if ("video".equals(note.type)) {
                Note.Media cover = findKind(note, "cover", -1);
                Note.Media video = findKind(note, "video", -1);
                if (video != null) {
                    String thumb = cover == null || cover.urls.isEmpty() ? "" : cover.urls.get(0);
                    List<Note.Media> media = new ArrayList<>();
                    media.add(video);
                    if (cover != null) {
                        media.add(cover);
                    }
                    items.add(new Item(i, title, KIND_VIDEO, thumb,
                            null, video.urls, false, "视频", media, noteKey + "|video"));
                } else if (cover != null && !cover.urls.isEmpty()) {
                    List<Note.Media> media = new ArrayList<>();
                    media.add(cover);
                    items.add(new Item(i, title, KIND_COVER, cover.urls.get(0),
                            cover.urls, null, false, "封面", media, noteKey + "|cover"));
                }
                continue;
            }

            for (Note.Media media : note.media) {
                if (!"image".equals(media.kind)) {
                    continue;
                }
                Note.Media live = findKind(note, "live_video", media.index);
                List<Note.Media> grouped = new ArrayList<>();
                grouped.add(media);
                if (live != null) {
                    grouped.add(live);
                }
                String label = live == null ? "图片 " + pad(media.index) : "实况 " + pad(media.index);
                items.add(new Item(i, title, KIND_IMAGE,
                        media.urls.isEmpty() ? "" : media.urls.get(0),
                        media.urls,
                        live == null ? null : live.urls,
                        live != null,
                        label,
                        grouped,
                        noteKey + "|image|" + media.index));
            }
        }
        return items;
    }

    private static Note.Media findKind(Note note, String kind, int index) {
        for (Note.Media media : note.media) {
            if (kind.equals(media.kind) && (index < 0 || media.index == index)) {
                return media;
            }
        }
        return null;
    }

    private static String pad(int index) {
        return index < 10 ? "0" + index : String.valueOf(index);
    }
}
