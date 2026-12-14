package com.xhs.downloader;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 从分享文案中提取链接，并还原 xhslink 短链（Python urls.py 的移植）。 */
public final class ShareLink {

    public static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                    + "AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/131.0.0.0 Safari/537.36";
    static final String MOBILE_UA =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) "
                    + "AppleWebKit/605.1.15 (KHTML, like Gecko) "
                    + "Version/17.0 Mobile/15E148 Safari/604.1";

    private static final String[] NOTE_HOSTS = {
            "xiaohongshu.com", "www.xiaohongshu.com", "rednote.com", "www.rednote.com"
    };
    private static final String[] SHORT_HOSTS = {
            "xhslink.com", "www.xhslink.com", "xhslink.cn", "www.xhslink.cn"
    };

    private static final Pattern URL_RE =
            Pattern.compile("https?://[^\\s<>\"'，。；！？、）】》]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern BARE_RE = Pattern.compile(
            "(?i)\\b((?:www\\.)?(?:xhslink\\.(?:com|cn)|xiaohongshu\\.com|rednote\\.com)"
                    + "/[^\\s<>\"'，。；！？、）】》]+)");
    private static final Pattern NOTE_PATH_RE =
            Pattern.compile("/(?:explore|discovery/item)/([0-9A-Za-z]+)");
    private static final Pattern PROFILE_PATH_RE =
            Pattern.compile("/user/profile/([0-9A-Za-z_-]+)");
    private static final String TRAILING = "，。；！？、）】》.,;!?)]}>\"'";

    public static final String TYPE_NOTE = "note";
    public static final String TYPE_PROFILE = "profile";

    public static class Resolved {
        public String type = TYPE_NOTE;
        public String noteId = "";
        public String noteUrl = "";
        public String userId = "";
        public String profileUrl = "";
        public String xsecToken = "";
        public String xsecSource = "pc_share";
        public String shortUrl = "";
        public String warning = "";
    }

    /** 解析出的目标，可能是笔记，也可能是用户主页。 */
    static class NoteInfo {
        boolean profile;
        String noteId;
        String noteUrl;
        String userId;
        String profileUrl;
        String xsecToken;
        String xsecSource;
    }

    private ShareLink() {
    }

    private static String hostOf(String url) {
        try {
            String host = new URL(url).getHost();
            return host == null ? "" : host.toLowerCase(Locale.ROOT);
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean in(String[] values, String value) {
        for (String item : values) {
            if (item.equals(value)) {
                return true;
            }
        }
        return false;
    }

    public static String extractShareUrl(String text) {
        if (text == null) {
            return "";
        }
        String value = text.trim().replace("&amp;", "&");
        if (value.isEmpty()) {
            return "";
        }

        Matcher m = URL_RE.matcher(value);
        if (m.find()) {
            String url = stripTrailing(m.group());
            String host = hostOf(url);
            if (in(NOTE_HOSTS, host) || in(SHORT_HOSTS, host)) {
                return url;
            }
        }
        m = BARE_RE.matcher(value);
        if (m.find()) {
            return "https://" + stripTrailing(m.group(1));
        }
        return "";
    }

    private static String stripTrailing(String value) {
        int end = value.length();
        while (end > 0 && TRAILING.indexOf(value.charAt(end - 1)) >= 0) {
            end--;
        }
        return value.substring(0, end);
    }

    public static boolean isNoteUrl(String url) {
        return in(NOTE_HOSTS, hostOf(url)) && NOTE_PATH_RE.matcher(pathOf(url)).find();
    }

    public static boolean isProfileUrl(String url) {
        return in(NOTE_HOSTS, hostOf(url)) && PROFILE_PATH_RE.matcher(pathOf(url)).find();
    }

    public static boolean isShortUrl(String url) {
        return in(SHORT_HOSTS, hostOf(url));
    }

    private static String pathOf(String url) {
        try {
            String path = new URL(url).getPath();
            return path == null ? "" : path;
        } catch (Exception e) {
            return "";
        }
    }

    private static Map<String, String> queryOf(String url) {
        Map<String, String> result = new HashMap<>();
        try {
            String query = new URL(url).getQuery();
            if (query == null) {
                return result;
            }
            for (String part : query.split("&")) {
                if (part.isEmpty() || !part.contains("=")) {
                    continue;
                }
                int index = part.indexOf('=');
                String key = URLDecoder.decode(part.substring(0, index), "UTF-8");
                String value = URLDecoder.decode(part.substring(index + 1), "UTF-8");
                if (!result.containsKey(key)) {
                    result.put(key, value);
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    private static NoteInfo noteInfo(String url) {
        NoteInfo info = targetInfo(url);
        return info != null && !info.profile ? info : null;
    }

    /** 识别笔记或用户主页链接。 */
    private static NoteInfo targetInfo(String url) {
        String decoded = url.replace("&amp;", "&").trim();
        if (!in(NOTE_HOSTS, hostOf(decoded))) {
            return null;
        }
        String path = pathOf(decoded);
        Map<String, String> query = queryOf(decoded);
        Matcher profile = PROFILE_PATH_RE.matcher(path);
        if (profile.find()) {
            NoteInfo info = new NoteInfo();
            info.profile = true;
            info.userId = profile.group(1);
            info.profileUrl = decoded;
            info.xsecToken = query.containsKey("xsec_token") ? query.get("xsec_token") : "";
            info.xsecSource = query.containsKey("xsec_source")
                    ? query.get("xsec_source") : "pc_share";
            return info;
        }
        Matcher m = NOTE_PATH_RE.matcher(path);
        if (!m.find()) {
            return null;
        }
        NoteInfo info = new NoteInfo();
        info.noteId = m.group(1);
        info.noteUrl = decoded;
        info.xsecToken = query.containsKey("xsec_token") ? query.get("xsec_token") : "";
        info.xsecSource = query.containsKey("xsec_source") ? query.get("xsec_source") : "pc_share";
        return info;
    }

    static NoteInfo noteFromRedirect(String value, int depth) {
        if (value == null || value.isEmpty() || depth > 3) {
            return null;
        }
        value = value.replace("&amp;", "&").trim();
        if (isNoteUrl(value) || isProfileUrl(value)) {
            return targetInfo(value);
        }
        Map<String, String> query = queryOf(value);
        for (String key : new String[]{"redirectPath", "originalUrl", "url"}) {
            String candidate = query.get(key);
            if (candidate != null) {
                NoteInfo info = noteFromRedirect(candidate, depth + 1);
                if (info != null) {
                    return info;
                }
            }
        }
        return null;
    }

    private static NoteInfo resolveWithHttp(String shortUrl, int timeoutMs) {
        String[] agents = {DESKTOP_UA, MOBILE_UA};
        for (String agent : agents) {
            HttpURLConnection conn = null;
            String finalUrl = shortUrl;
            try {
                conn = (HttpURLConnection) new URL(shortUrl).openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(timeoutMs);
                conn.setReadTimeout(timeoutMs);
                conn.setRequestProperty("User-Agent", agent);
                conn.setRequestProperty("Accept",
                        "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
                conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
                conn.getResponseCode();

                finalUrl = conn.getURL().toString();
                NoteInfo info = noteFromRedirect(finalUrl, 0);
                if (info != null) {
                    return info;
                }

                String location = conn.getHeaderField("Location");
                if (location != null && !location.isEmpty()) {
                    info = noteFromRedirect(new URL(new URL(shortUrl), location).toString(), 0);
                    if (info != null) {
                        return info;
                    }
                }

                InputStream stream = conn.getInputStream();
                if (stream != null) {
                    stream.close();
                }
            } catch (Exception ignored) {
                // 换下一个 UA 再试
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }
        return null;
    }

    public static Resolved resolve(String text, int timeoutMs) throws IOException {
        String url = extractShareUrl(text);
        if (url.isEmpty()) {
            throw new IOException(
                    "没有找到小红书链接。请粘贴 App 里「分享 → 复制链接」得到的整段文案，"
                            + "例如：https://xhslink.com/o/xxxxxx");
        }

        if (isProfileUrl(url)) {
            NoteInfo info = targetInfo(url);
            if (info == null) {
                throw new IOException("无法识别用户 ID：" + url);
            }
            Resolved resolved = new Resolved();
            resolved.type = TYPE_PROFILE;
            resolved.userId = info.userId;
            resolved.profileUrl = info.profileUrl;
            resolved.xsecToken = info.xsecToken;
            resolved.xsecSource = info.xsecSource;
            return resolved;
        }

        if (isNoteUrl(url)) {
            NoteInfo info = noteInfo(url);
            if (info == null) {
                throw new IOException("无法识别笔记 ID：" + url);
            }
            Resolved resolved = new Resolved();
            resolved.type = TYPE_NOTE;
            resolved.noteId = info.noteId;
            resolved.noteUrl = info.noteUrl;
            resolved.xsecToken = info.xsecToken;
            resolved.xsecSource = info.xsecSource;
            if (info.xsecToken.isEmpty()) {
                resolved.warning = "链接里没有 xsec_token。小红书目前要求分享链接必须带该参数，"
                        + "请回到 App 使用「分享 → 复制链接」，不要手动拼接浏览器地址。";
            }
            return resolved;
        }

        if (isShortUrl(url)) {
            NoteInfo info = resolveWithHttp(url, timeoutMs);
            Resolved resolved = new Resolved();
            resolved.shortUrl = url;
            if (info != null && info.profile) {
                resolved.type = TYPE_PROFILE;
                resolved.userId = info.userId;
                resolved.profileUrl = info.profileUrl;
                resolved.xsecToken = info.xsecToken;
                resolved.xsecSource = info.xsecSource;
            } else if (info != null) {
                resolved.type = TYPE_NOTE;
                resolved.noteId = info.noteId;
                resolved.noteUrl = info.noteUrl;
                resolved.xsecToken = info.xsecToken;
                resolved.xsecSource = info.xsecSource;
            } else {
                resolved.type = TYPE_NOTE;
                resolved.noteUrl = url;
                resolved.warning = "短链未通过 HTTP 跳转解析出目标地址，将改用内置浏览器直接打开。";
            }
            return resolved;
        }

        throw new IOException("暂不支持这个链接。支持 xhslink.com / xhslink.cn 短链，以及 "
                + "xiaohongshu.com 的笔记链接和用户主页链接。");
    }
}
