package com.xhs.downloader;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 预览网格的勾选统计与按笔记汇总待下载媒体。 */
final class PreviewSelection {

    private PreviewSelection() {
    }

    static int selectedCount(List<PreviewItems.Item> items) {
        int count = 0;
        for (PreviewItems.Item item : items) {
            if (item.isSelected()) {
                count++;
            }
        }
        return count;
    }

    static boolean allSelected(List<PreviewItems.Item> items) {
        return !items.isEmpty() && selectedCount(items) == items.size();
    }

    /**
     * key 为笔记在本次解析结果中的序号，value 为该笔记被勾选项目包含的媒体。
     * 实况项会同时放入图片和实况视频，保证作为一个整体下载。
     */
    static Map<Integer, List<Note.Media>> mediaByNote(List<PreviewItems.Item> items) {
        Map<Integer, List<Note.Media>> result = new LinkedHashMap<>();
        for (PreviewItems.Item item : items) {
            if (!item.isSelected()) {
                continue;
            }
            List<Note.Media> media = result.get(item.noteIndex);
            if (media == null) {
                media = new ArrayList<>();
                result.put(item.noteIndex, media);
            }
            for (Note.Media entry : item.media) {
                if (!media.contains(entry)) {
                    media.add(entry);
                }
            }
        }
        return result;
    }
}
