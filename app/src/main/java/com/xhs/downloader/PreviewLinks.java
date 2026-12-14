package com.xhs.downloader;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 生成可复制的媒体原始链接。
 *
 * <p>每个预览项只取首选的 CDN 地址（解析器会给出多条备用地址，复制时只保留第一条），
 * 批量复制时按预览顺序拼接、自动去重，每行一条，方便直接粘贴到浏览器或下载工具。</p>
 */
final class PreviewLinks {

    private PreviewLinks() {
    }

    /** 单个预览项对应的链接：视频取视频地址，图片取原图，实况图同时包含静态帧与实况视频。 */
    static List<String> of(PreviewItems.Item item) {
        List<String> links = new ArrayList<>();
        if (item == null) {
            return links;
        }
        if (PreviewItems.KIND_VIDEO.equals(item.kind)) {
            addFirst(links, item.videoUrls);
            if (links.isEmpty()) {
                addFirst(links, item.imageUrls);
            }
        } else if (PreviewItems.KIND_COVER.equals(item.kind)) {
            addFirst(links, item.imageUrls);
        } else {
            addFirst(links, item.imageUrls);
            if (item.live) {
                addFirst(links, item.videoUrls);
            }
        }
        if (links.isEmpty()) {
            // 兜底：其它媒体类型（例如后续新增的音频）直接取各自的第一条地址。
            for (Note.Media media : item.media) {
                if (media != null) {
                    addFirst(links, media.urls);
                }
            }
        }
        return links;
    }

    /** 多个预览项的链接，按顺序拼接并去重，每行一条。 */
    static String textOf(List<PreviewItems.Item> items) {
        StringBuilder builder = new StringBuilder();
        for (String link : linksOf(items)) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(link);
        }
        return builder.toString();
    }

    /** 单个预览项的链接文本。 */
    static String textOf(PreviewItems.Item item) {
        StringBuilder builder = new StringBuilder();
        for (String link : of(item)) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(link);
        }
        return builder.toString();
    }

    /** 多个预览项去重后的链接数量。 */
    static int countOf(List<PreviewItems.Item> items) {
        return linksOf(items).size();
    }

    /** 只保留处于勾选状态的预览项。 */
    static List<PreviewItems.Item> selected(List<PreviewItems.Item> items) {
        List<PreviewItems.Item> chosen = new ArrayList<>();
        if (items == null) {
            return chosen;
        }
        for (PreviewItems.Item item : items) {
            if (item != null && item.isSelected()) {
                chosen.add(item);
            }
        }
        return chosen;
    }

    private static List<String> linksOf(List<PreviewItems.Item> items) {
        Set<String> links = new LinkedHashSet<>();
        if (items != null) {
            for (PreviewItems.Item item : items) {
                links.addAll(of(item));
            }
        }
        return new ArrayList<>(links);
    }

    private static void addFirst(List<String> target, List<String> urls) {
        if (urls == null) {
            return;
        }
        for (String url : urls) {
            String value = url == null ? "" : url.trim();
            if (!value.isEmpty()) {
                if (!target.contains(value)) {
                    target.add(value);
                }
                return;
            }
        }
    }
}
