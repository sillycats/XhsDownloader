package com.xhs.downloader;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.MediaStore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 下载媒体并写入手机 Download/XHS 目录。
 * Android 10+ 使用 MediaStore（无需存储权限），旧版本写入公共下载目录。
 */
public final class Downloader {

    public interface Log {
        void onLog(String message);
    }

    public static class SaveResult {
        public String noteId = "";
        public String title = "";
        public String typeLabel = "";
        public String authorName = "";
        public String publishTimeText = "";
        public String dirPath = "";
        public int imageCount;
        public int liveVideoCount;
        public boolean hasVideo;
        public boolean hasCover;
        public final List<String> errors = new ArrayList<>();
        public final List<String> warnings = new ArrayList<>();
    }

    private static final Pattern INVALID_CHARS =
            Pattern.compile("[\\\\/:*?\"<>|\\r\\n\\t]+");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final String BASE_FOLDER = "Download/XHS/";

    private Downloader() {
    }

    static String safeFolderName(String noteId, String title) {
        String clean = title == null ? "" : INVALID_CHARS.matcher(title).replaceAll("_");
        clean = SPACES.matcher(clean).replaceAll("_").trim();
        clean = trimChars(clean, "._ ");
        if (clean.length() > 70) {
            clean = trimChars(clean.substring(0, 70), "._ ");
        }
        if (clean.isEmpty()) {
            return noteId == null || noteId.isEmpty() ? "note" : noteId;
        }
        return (noteId == null || noteId.isEmpty() ? "" : noteId + "_") + clean;
    }

    private static String trimChars(String value, String chars) {
        int start = 0;
        int end = value.length();
        while (start < end && chars.indexOf(value.charAt(start)) >= 0) {
            start++;
        }
        while (end > start && chars.indexOf(value.charAt(end - 1)) >= 0) {
            end--;
        }
        return value.substring(start, end);
    }

    static String humanSize(long bytes) {
        double value = bytes;
        String[] units = {"B", "KB", "MB", "GB"};
        for (int i = 0; i < units.length; i++) {
            if (value < 1024 || i == units.length - 1) {
                return i == 0
                        ? String.format(java.util.Locale.US, "%.0f %s", value, units[i])
                        : String.format(java.util.Locale.US, "%.1f %s", value, units[i]);
            }
            value /= 1024.0;
        }
        return bytes + " B";
    }

    static String mimeOf(String filename) {
        String name = filename.toLowerCase(java.util.Locale.ROOT);
        if (name.endsWith(".mp4")) {
            return "video/mp4";
        }
        if (name.endsWith(".webp")) {
            return "image/webp";
        }
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".json")) {
            return "application/json";
        }
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        return "application/octet-stream";
    }

    private static class Output {
        final ContentResolver resolver;
        final boolean useMediaStore;
        final String folder;
        final File legacyDir;
        final Map<OutputStream, Uri> pendingUris = new HashMap<>();
        final Map<OutputStream, File> pendingFiles = new HashMap<>();

        Output(Context context, String folder) {
            this.resolver = context.getContentResolver();
            this.useMediaStore = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q;
            this.folder = folder;
            this.legacyDir = new File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "XHS/" + folder);
        }

        OutputStream open(String relativePath, String mime) throws IOException {
            if (useMediaStore) {
                String name = relativePath;
                String sub = "";
                int slash = relativePath.lastIndexOf('/');
                if (slash >= 0) {
                    name = relativePath.substring(slash + 1);
                    sub = relativePath.substring(0, slash);
                }
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, name);
                values.put(MediaStore.Downloads.MIME_TYPE, mime);
                String dirPath = BASE_FOLDER + folder + (sub.isEmpty() ? "" : "/" + sub);
                values.put(MediaStore.Downloads.RELATIVE_PATH, dirPath);
                values.put(MediaStore.Downloads.IS_PENDING, 1);

                Uri collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
                // 重复解析同一条笔记时覆盖旧文件，避免出现 "01 (1).jpg" 这类副本。
                try (Cursor existing = resolver.query(
                        collection,
                        new String[]{MediaStore.Downloads._ID},
                        MediaStore.Downloads.RELATIVE_PATH + " IN (?, ?) AND "
                                + MediaStore.Downloads.DISPLAY_NAME + " = ?",
                        new String[]{dirPath, dirPath + "/", name},
                        null)) {
                    if (existing != null) {
                        while (existing.moveToNext()) {
                            resolver.delete(
                                    ContentUris.withAppendedId(collection, existing.getLong(0)),
                                    null, null);
                        }
                    }
                }

                Uri uri = resolver.insert(collection, values);
                if (uri == null) {
                    throw new IOException("无法创建下载文件：" + relativePath);
                }
                OutputStream stream = resolver.openOutputStream(uri);
                if (stream == null) {
                    resolver.delete(uri, null, null);
                    throw new IOException("无法写入下载文件：" + relativePath);
                }
                pendingUris.put(stream, uri);
                return stream;
            }

            File target = new File(legacyDir, relativePath);
            File parent = target.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("无法创建目录：" + parent.getAbsolutePath());
            }
            OutputStream stream = new BufferedOutputStream(new FileOutputStream(target));
            pendingFiles.put(stream, target);
            return stream;
        }

        void commit(OutputStream stream) {
            Uri uri = pendingUris.remove(stream);
            pendingFiles.remove(stream);
            try {
                stream.close();
            } catch (IOException ignored) {
            }
            if (uri != null) {
                try {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Downloads.IS_PENDING, 0);
                    resolver.update(uri, values, null, null);
                } catch (Exception ignored) {
                }
            }
        }

        void abort(OutputStream stream) {
            Uri uri = pendingUris.remove(stream);
            File file = pendingFiles.remove(stream);
            try {
                stream.close();
            } catch (IOException ignored) {
            }
            if (uri != null) {
                try {
                    resolver.delete(uri, null, null);
                } catch (Exception ignored) {
                }
            }
            if (file != null) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }

        String display(String relativePath) {
            String base = useMediaStore
                    ? Environment.getExternalStorageDirectory().getAbsolutePath()
                    + "/" + BASE_FOLDER + folder
                    : legacyDir.getAbsolutePath();
            return relativePath.isEmpty() ? base : base + "/" + relativePath;
        }
    }

    private static class DownloadHit {
        final long bytes;
        final String url;

        DownloadHit(long bytes, String url) {
            this.bytes = bytes;
            this.url = url;
        }
    }

    private static DownloadHit downloadOne(Output output, Note.Media media, int timeoutMs)
            throws IOException {
        String lastError = "";
        int attempts = 0;
        for (int attempt = 0; attempt < 2; attempt++) {
            boolean retryable = false;
            attempts++;
            for (String url : media.urls) {
            HttpURLConnection conn = null;
            OutputStream stream = null;
            try {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(Math.min(timeoutMs, 20000));
                conn.setReadTimeout(120000);
                conn.setRequestProperty("User-Agent", ShareLink.DESKTOP_UA);
                conn.setRequestProperty("Referer", "https://www.xiaohongshu.com/");
                conn.setRequestProperty("Accept", "*/*");
                conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");

                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    throw new IOException("HTTP " + code);
                }
                String contentType = conn.getContentType();
                if (contentType != null && contentType.toLowerCase(java.util.Locale.ROOT)
                        .contains("text/html")) {
                    throw new IOException("服务器返回了 HTML 页面，可能被拦截");
                }

                stream = output.open(media.filename, mimeOf(media.filename));
                long total = 0;
                byte[] buffer = new byte[256 * 1024];
                try (InputStream in = conn.getInputStream()) {
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        stream.write(buffer, 0, read);
                        total += read;
                    }
                }
                stream.flush();
                if (total <= 0) {
                    throw new IOException("下载得到的文件为空");
                }
                output.commit(stream);
                return new DownloadHit(total, url);
            } catch (Exception e) {
                lastError = e.getMessage() == null ? e.toString() : e.getMessage();
                retryable = isRetryable(lastError);
                if (stream != null) {
                    output.abort(stream);
                }
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
            }
            if (!retryable) {
                break;
            }
            try {
                Thread.sleep(400);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new IOException("下载 " + media.filename + " 失败（已尝试 "
                + media.urls.size() + " 个地址、" + attempts + " 轮）：" + lastError);
    }

    static boolean isRetryable(String message) {
        if (message == null) {
            return true;
        }
        String upper = message.toUpperCase(java.util.Locale.ROOT);
        if (upper.contains("HTTP 4")
                && !upper.contains("HTTP 408") && !upper.contains("HTTP 429")) {
            return false;
        }
        return !message.contains("HTML")
                && !message.contains("为空")
                && !Errors.isNoSpace(message);
    }

    private static final long MIN_FREE_BYTES = 20L * 1024 * 1024;

    /** 下载前检查剩余空间，避免连续失败后才提示。 */
    static void ensureFreeSpace(long availableBytes) throws IOException {
        if (availableBytes > 0 && availableBytes < MIN_FREE_BYTES) {
            throw new IOException("手机存储空间不足（剩余 "
                    + humanSize(availableBytes) + "），请清理后重试。");
        }
    }

    private static void ensureFreeSpace() throws IOException {
        try {
            StatFs stat = new StatFs(Environment.getExternalStorageDirectory().getAbsolutePath());
            ensureFreeSpace(stat.getAvailableBytes());
        } catch (IllegalArgumentException ignored) {
            // 某些设备无法读取外部存储状态时跳过预检查，交给实际写入报错。
        }
    }

    private static void writeText(Output output, String relativePath, String text) throws IOException {
        OutputStream stream = output.open(relativePath, mimeOf(relativePath));
        boolean ok = false;
        try {
            stream.write(text.getBytes(StandardCharsets.UTF_8));
            stream.flush();
            output.commit(stream);
            ok = true;
        } finally {
            if (!ok) {
                output.abort(stream);
            }
        }
    }

    public static SaveResult save(Context context, Note note, String rawJson,
                                  String sourceUrl, Log log) throws Exception {
        return save(context, note, rawJson, sourceUrl, log, note.media);
    }

    /** 只下载 mediaToSave 中的文件，note.json / meta.json 仍会保存。 */
    public static SaveResult save(Context context, Note note, String rawJson,
                                  String sourceUrl, Log log,
                                  List<Note.Media> mediaToSave) throws Exception {
        ensureFreeSpace();
        SaveResult result = new SaveResult();
        result.noteId = note.noteId;
        result.title = note.displayTitle();
        result.typeLabel = note.typeLabel();
        result.authorName = note.authorName;
        result.publishTimeText = note.publishTimeText();
        result.warnings.addAll(note.warnings);

        String folder = safeFolderName(note.noteId, note.title);
        Output output = new Output(context, folder);
        result.dirPath = output.display("");

        // 与 Python 版一致：先保存原始 note.json
        writeText(output, "note.json", rawJson);
        log.onLog("已保存 note.json");

        JSONArray downloads = new JSONArray();
        JSONArray errors = new JSONArray();
        JSONObject files = new JSONObject();
        JSONArray imageFiles = new JSONArray();
        JSONArray liveFiles = new JSONArray();
        files.put("video", JSONObject.NULL);
        files.put("cover", JSONObject.NULL);
        files.put("images", imageFiles);
        files.put("live_videos", liveFiles);

        List<Note.Media> selectedMedia = mediaToSave == null ? note.media : mediaToSave;
        for (Note.Media media : selectedMedia) {
            try {
                DownloadHit hit = downloadOne(output, media, 20000);
                JSONObject entry = new JSONObject();
                entry.put("kind", media.kind);
                entry.put("file", media.filename);
                entry.put("bytes", hit.bytes);
                entry.put("skipped", false);
                entry.put("url", hit.url);
                downloads.put(entry);

                switch (media.kind) {
                    case "video":
                        files.put("video", media.filename);
                        result.hasVideo = true;
                        break;
                    case "cover":
                        files.put("cover", media.filename);
                        result.hasCover = true;
                        break;
                    case "image":
                        imageFiles.put(media.filename);
                        result.imageCount++;
                        break;
                    case "live_video":
                        liveFiles.put(media.filename);
                        result.liveVideoCount++;
                        break;
                    default:
                        break;
                }
                log.onLog("  ✓ " + media.filename + "（" + humanSize(hit.bytes) + "）");
            } catch (Exception e) {
                String message = Errors.friendly(e);
                errors.put(message);
                result.errors.add(message);
                log.onLog("  ✗ " + message);
            }
        }

        JSONObject meta = new JSONObject();
        meta.put("note_id", note.noteId);
        meta.put("type", note.type);
        meta.put("type_label", note.typeLabel());
        meta.put("title", note.title);
        meta.put("desc", note.desc);
        JSONObject author = new JSONObject();
        author.put("id", note.authorId);
        author.put("name", note.authorName);
        meta.put("author", author);
        meta.put("tags", new JSONArray(note.tags));
        meta.put("publish_time", note.publishTime == null ? JSONObject.NULL : note.publishTime);
        meta.put("publish_time_text", note.publishTimeText());
        meta.put("ip_location", note.ipLocation);
        meta.put("source_url", sourceUrl == null ? "" : sourceUrl);
        meta.put("interact", note.interact);
        meta.put("warnings", new JSONArray(note.warnings));
        meta.put("saved_dir", result.dirPath);
        meta.put("files", files);
        meta.put("downloads", downloads);
        meta.put("errors", errors);
        writeText(output, "meta.json", meta.toString(2));
        log.onLog("已保存 meta.json");

        return result;
    }
}
