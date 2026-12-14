package com.xhs.downloader;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** 解析结果模型，与 Python 版 ParsedNote 对应。 */
public class Note {

    public static class Media {
        public final String kind;      // image | live_video | video | cover
        public final String filename;  // images/01.jpg 或 video.mp4
        public final List<String> urls;
        public final int index;
        public final String label;

        public Media(String kind, String filename, List<String> urls, int index, String label) {
            this.kind = kind;
            this.filename = filename;
            this.urls = urls;
            this.index = index;
            this.label = label;
        }
    }

    public String noteId = "";
    public String type = "";
    public String title = "";
    public String desc = "";
    public String authorName = "";
    public String authorId = "";
    public String ipLocation = "";
    public String sourceUrl = "";
    public List<String> tags = new ArrayList<>();
    public Long publishTime;
    public List<Media> media = new ArrayList<>();
    public JSONObject interact = new JSONObject();
    public List<String> warnings = new ArrayList<>();
    public JSONObject raw;

    public String typeLabel() {
        switch (type) {
            case "video":
                return "视频";
            case "album":
                return "图集";
            case "live":
                return "实况图";
            case "text":
                return "纯文字";
            default:
                return type;
        }
    }

    public String displayTitle() {
        String value = title == null ? "" : title.trim();
        return value.isEmpty() ? "无标题笔记" : value;
    }

    public String publishTimeText() {
        if (publishTime == null) {
            return "";
        }
        try {
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA);
            fmt.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
            return fmt.format(new Date(publishTime));
        } catch (Exception e) {
            return "";
        }
    }
}
