package com.xhs.downloader;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 把小红书 note JSON 归一化成可下载结构（Python parser.py 的 Android 移植）。 */
public final class NoteParser {

    private static final String[] IMAGE_HOSTS = {
            "https://sns-img-bd.xhscdn.com",
            "https://ci.xiaohongshu.com",
    };
    private static final String VIDEO_ORIGIN_HOST = "https://sns-video-bd.xhscdn.com";

    private static final Pattern NOTE_ID_RE =
            Pattern.compile("/(?:explore|discovery/item)/([0-9A-Za-z]+)");

    private NoteParser() {
    }

    private static String str(JSONObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.isNull(key)) {
            return "";
        }
        Object value = obj.opt(key);
        return value == null ? "" : String.valueOf(value);
    }

    private static List<String> dedupe(List<String> values) {
        Set<String> set = new LinkedHashSet<>();
        for (String value : values) {
            if (value != null && !value.isEmpty()) {
                set.add(value);
            }
        }
        return new ArrayList<>(set);
    }

    public static String extractNoteId(String text) {
        if (text == null) {
            return "";
        }
        Matcher m = NOTE_ID_RE.matcher(text);
        return m.find() ? m.group(1) : "";
    }

    /** 与 Python urllib.parse.quote(s, safe="/") 对齐。 */
    static String quotePath(String value) {
        StringBuilder sb = new StringBuilder();
        for (byte b : value.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xFF;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '-' || c == '_' || c == '.' || c == '~' || c == '/') {
                sb.append((char) c);
            } else {
                sb.append('%').append(Character.toUpperCase(Character.forDigit(c >> 4, 16)))
                        .append(Character.toUpperCase(Character.forDigit(c & 0xF, 16)));
            }
        }
        return sb.toString();
    }

    private static List<String> imageUrls(JSONObject image) {
        List<String> urls = new ArrayList<>();
        String fileId = str(image, "fileId");
        if (!fileId.isEmpty()) {
            if (fileId.startsWith("http")) {
                urls.add(fileId);
            } else {
                String safeId = quotePath(fileId.startsWith("/") ? fileId.substring(1) : fileId);
                urls.add(IMAGE_HOSTS[0] + "/" + safeId);
                urls.add(IMAGE_HOSTS[1] + "/" + safeId + "?imageView2/format/jpg");
            }
        }

        for (String key : new String[]{"urlDefault", "urlPre", "url"}) {
            String value = str(image, key);
            if (value.startsWith("http")) {
                urls.add(value);
            }
        }

        JSONArray infoList = image.optJSONArray("infoList");
        if (infoList != null) {
            for (int i = 0; i < infoList.length(); i++) {
                JSONObject info = infoList.optJSONObject(i);
                if (info != null) {
                    String value = str(info, "url");
                    if (value.startsWith("http")) {
                        urls.add(value);
                    }
                }
            }
        }
        return dedupe(urls);
    }

    static String imageExt(String url) {
        String lowered = url == null ? "" : url.toLowerCase();
        if (lowered.contains("format/webp") || lowered.contains(".webp")) {
            return ".webp";
        }
        if (lowered.contains("format/png") || lowered.endsWith(".png")) {
            return ".png";
        }
        return ".jpg";
    }

    private static final class StreamEntry {
        final String codec;
        final JSONObject item;
        final List<String> urls;

        StreamEntry(String codec, JSONObject item, List<String> urls) {
            this.codec = codec;
            this.item = item;
            this.urls = urls;
        }
    }

    private static int codecPref(String codec) {
        switch (codec == null ? "" : codec) {
            case "h264":
                return 4;
            case "h265":
                return 3;
            case "h266":
                return 1;
            case "av1":
                return 1;
            default:
                return 0;
        }
    }

    private static List<StreamEntry> iterStreamUrls(JSONObject stream) {
        List<StreamEntry> entries = new ArrayList<>();
        if (stream == null) {
            return entries;
        }
        Iterator<String> keys = stream.keys();
        while (keys.hasNext()) {
            String codec = keys.next();
            JSONArray items = stream.optJSONArray(codec);
            if (items == null) {
                continue;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                List<String> urls = new ArrayList<>();
                JSONArray backups = item.optJSONArray("backupUrls");
                if (backups != null) {
                    for (int j = 0; j < backups.length(); j++) {
                        String value = backups.optString(j, "");
                        if (value.startsWith("http")) {
                            urls.add(value);
                        }
                    }
                }
                String master = str(item, "masterUrl");
                if (master.startsWith("http")) {
                    urls.add(master);
                }
                urls = dedupe(urls);
                if (!urls.isEmpty()) {
                    entries.add(new StreamEntry(codec, item, urls));
                }
            }
        }
        return entries;
    }

    private static List<String> bestStreamUrls(JSONObject stream) {
        List<StreamEntry> entries = iterStreamUrls(stream);
        if (entries.isEmpty()) {
            return new ArrayList<>();
        }
        Collections.sort(entries, new Comparator<StreamEntry>() {
            @Override
            public int compare(StreamEntry a, StreamEntry b) {
                int ha = a.item.optInt("height", 0);
                int hb = b.item.optInt("height", 0);
                if (ha != hb) {
                    return Integer.compare(hb, ha);
                }
                int ba = a.item.optInt("videoBitrate", a.item.optInt("avgBitrate", 0));
                int bb = b.item.optInt("videoBitrate", b.item.optInt("avgBitrate", 0));
                if (ba != bb) {
                    return Integer.compare(bb, ba);
                }
                return Integer.compare(codecPref(b.codec), codecPref(a.codec));
            }
        });
        List<String> urls = new ArrayList<>();
        for (StreamEntry entry : entries) {
            urls.addAll(entry.urls);
        }
        return dedupe(urls);
    }

    private static List<String> walkMediaV2(Object value, List<String> urls) {
        if (value instanceof JSONObject) {
            JSONObject obj = (JSONObject) value;
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                Object child = obj.opt(key);
                if ("default_screencast_stream".equals(key) || "masterUrl".equals(key)) {
                    if (child instanceof String && ((String) child).startsWith("http")) {
                        urls.add((String) child);
                    }
                } else if ("backupUrls".equals(key) && child instanceof JSONArray) {
                    JSONArray arr = (JSONArray) child;
                    for (int i = 0; i < arr.length(); i++) {
                        String item = arr.optString(i, "");
                        if (item.startsWith("http")) {
                            urls.add(item);
                        }
                    }
                } else if (child instanceof JSONObject || child instanceof JSONArray) {
                    walkMediaV2(child, urls);
                }
            }
        } else if (value instanceof JSONArray) {
            JSONArray arr = (JSONArray) value;
            for (int i = 0; i < arr.length(); i++) {
                Object child = arr.opt(i);
                if (child instanceof JSONObject || child instanceof JSONArray) {
                    walkMediaV2(child, urls);
                }
            }
        }
        return urls;
    }

    private static List<String> mediaV2Urls(JSONObject video) {
        if (video == null) {
            return new ArrayList<>();
        }
        Object raw = video.opt("mediaV2");
        List<String> urls = new ArrayList<>();
        Object parsed = raw;
        if (raw instanceof String) {
            try {
                parsed = new JSONTokener((String) raw).nextValue();
            } catch (Exception e) {
                return urls;
            }
        }
        if (parsed instanceof JSONObject || parsed instanceof JSONArray) {
            walkMediaV2(parsed, urls);
        }
        return dedupe(urls);
    }

    private static List<String> videoUrls(JSONObject video) {
        List<String> urls = new ArrayList<>();
        JSONObject consumer = video.optJSONObject("consumer");
        String originKey = str(consumer, "originVideoKey");
        if (!originKey.isEmpty()) {
            String key = originKey.startsWith("/") ? originKey.substring(1) : originKey;
            urls.add(VIDEO_ORIGIN_HOST + "/" + quotePath(key));
        }

        JSONObject media = video.optJSONObject("media");
        if (media != null) {
            urls.addAll(bestStreamUrls(media.optJSONObject("stream")));
        }

        if (urls.isEmpty()) {
            urls.addAll(mediaV2Urls(video));
        }
        return dedupe(urls);
    }

    private static List<String> liveVideoUrls(JSONObject image) {
        List<String> urls = bestStreamUrls(image.optJSONObject("stream"));
        JSONObject video = image.optJSONObject("video");
        if (urls.isEmpty() && video != null) {
            JSONObject media = video.optJSONObject("media");
            if (media != null) {
                urls.addAll(bestStreamUrls(media.optJSONObject("stream")));
            }
            if (urls.isEmpty()) {
                urls.addAll(bestStreamUrls(video.optJSONObject("stream")));
            }
            if (urls.isEmpty()) {
                urls.addAll(mediaV2Urls(video));
            }
        }
        return dedupe(urls);
    }

    private static List<String> tagNames(JSONObject note) {
        List<String> result = new ArrayList<>();
        JSONArray tags = note.optJSONArray("tagList");
        if (tags != null) {
            for (int i = 0; i < tags.length(); i++) {
                Object tag = tags.opt(i);
                String value;
                if (tag instanceof String) {
                    value = (String) tag;
                } else if (tag instanceof JSONObject) {
                    JSONObject obj = (JSONObject) tag;
                    value = str(obj, "name");
                    if (value.isEmpty()) {
                        value = str(obj, "title");
                    }
                } else {
                    continue;
                }
                value = value.trim();
                if (value.startsWith("#")) {
                    value = value.substring(1);
                }
                if (!value.isEmpty()) {
                    result.add(value);
                }
            }
        }
        return dedupe(result);
    }

    private static JSONObject interactInfo(JSONObject note) {
        JSONObject info = note.optJSONObject("interactInfo");
        JSONObject result = new JSONObject();
        if (info == null) {
            return result;
        }
        for (String key : new String[]{"likedCount", "collectedCount", "commentCount", "shareCount"}) {
            if (info.has(key) && !info.isNull(key)) {
                try {
                    result.put(key, info.opt(key));
                } catch (Exception ignored) {
                }
            }
        }
        return result;
    }

    public static Note parse(JSONObject note, String sourceUrl) {
        if (note == null) {
            throw new IllegalArgumentException("笔记数据格式异常");
        }
        Note result = new Note();
        result.raw = note;

        String noteId = str(note, "noteId");
        if (noteId.isEmpty()) {
            noteId = extractNoteId(sourceUrl);
        }
        if (noteId.isEmpty()) {
            throw new IllegalArgumentException("笔记数据里没有 noteId");
        }
        result.noteId = noteId;
        result.sourceUrl = sourceUrl == null ? "" : sourceUrl;

        JSONObject user = note.optJSONObject("user");
        String title = str(note, "title").trim();
        String desc = str(note, "desc").trim();
        result.title = title;
        result.desc = desc;
        result.tags = tagNames(note);
        if (user != null) {
            String name = str(user, "nickname");
            if (name.isEmpty()) {
                name = str(user, "nickName");
            }
            result.authorName = name.trim();
            result.authorId = str(user, "userId").trim();
        }
        result.ipLocation = str(note, "ipLocation").trim();
        result.interact = interactInfo(note);

        List<JSONObject> images = new ArrayList<>();
        JSONArray imageList = note.optJSONArray("imageList");
        if (imageList != null) {
            for (int i = 0; i < imageList.length(); i++) {
                JSONObject image = imageList.optJSONObject(i);
                if (image != null) {
                    images.add(image);
                }
            }
        }

        JSONObject video = note.optJSONObject("video");
        if (video == null) {
            video = new JSONObject();
        }

        JSONObject mediaObj = video.optJSONObject("media");
        Object mediaV2 = video.opt("mediaV2");
        boolean isVideo = "video".equals(str(note, "type"))
                || (mediaObj != null && mediaObj.length() > 0)
                || (mediaV2 instanceof String && !((String) mediaV2).isEmpty())
                || (mediaV2 instanceof JSONObject && ((JSONObject) mediaV2).length() > 0)
                || video.optJSONObject("consumer") != null;

        List<Boolean> liveFlags = new ArrayList<>();
        int liveCount = 0;
        for (JSONObject image : images) {
            boolean live = image.optBoolean("livePhoto", false)
                    || !bestStreamUrls(image.optJSONObject("stream")).isEmpty();
            liveFlags.add(live);
            if (live) {
                liveCount++;
            }
        }

        if (isVideo) {
            result.type = "video";
        } else if (!images.isEmpty() && liveCount > 0) {
            result.type = "live";
        } else if (!images.isEmpty()) {
            result.type = "album";
        } else {
            result.type = "text";
        }

        if (isVideo) {
            List<String> urls = videoUrls(video);
            if (!urls.isEmpty()) {
                result.media.add(new Note.Media("video", "video.mp4", urls, 0, "视频"));
            } else {
                result.warnings.add("没有找到视频下载地址");
            }
            if (!images.isEmpty()) {
                List<String> coverUrls = imageUrls(images.get(0));
                if (!coverUrls.isEmpty()) {
                    result.media.add(new Note.Media(
                            "cover",
                            "cover" + imageExt(coverUrls.get(0)),
                            coverUrls,
                            1,
                            "视频封面"));
                } else {
                    result.warnings.add("没有找到视频封面地址");
                }
            }
        } else {
            for (int i = 0; i < images.size(); i++) {
                int index = i + 1;
                JSONObject image = images.get(i);
                boolean live = liveFlags.get(i);
                List<String> urls = imageUrls(image);
                if (!urls.isEmpty()) {
                    result.media.add(new Note.Media(
                            "image",
                            String.format("images/%02d%s", index, imageExt(urls.get(0))),
                            urls,
                            index,
                            live ? "实况图静态帧" : "图片"));
                } else {
                    result.warnings.add("第 " + index + " 张图片没有可用下载地址");
                }

                if (live) {
                    List<String> liveUrls = liveVideoUrls(image);
                    if (!liveUrls.isEmpty()) {
                        result.media.add(new Note.Media(
                                "live_video",
                                String.format("images/%02d_live.mp4", index),
                                liveUrls,
                                index,
                                "实况视频"));
                    } else {
                        result.warnings.add("第 " + index + " 张实况图没有找到关联视频地址");
                    }
                }
            }
            if (images.isEmpty()) {
                result.warnings.add("这条笔记没有图片或视频，可能是纯文字笔记");
            }
        }

        Object time = note.opt("time");
        if (time instanceof Number) {
            result.publishTime = ((Number) time).longValue();
        } else if (time instanceof String) {
            try {
                result.publishTime = Long.parseLong((String) time);
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }
}
