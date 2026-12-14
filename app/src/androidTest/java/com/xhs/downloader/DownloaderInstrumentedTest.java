package com.xhs.downloader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

/** 在真实 Android 设备/模拟器上验证短链解析、笔记解析和媒体下载保存。 */
@RunWith(AndroidJUnit4.class)
public class DownloaderInstrumentedTest {

    private String readAsset(Context context, String name) throws Exception {
        // 测试资源打包在 test APK 中，需要通过 instrumentation 的 context 读取。
        try (InputStream in = InstrumentationRegistry.getInstrumentation()
                .getContext().getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    @Test
    public void resolvesRealShortLinkOnDevice() throws Exception {
        ShareLink.Resolved resolved = ShareLink.resolve("http://xhslink.com/o/8PkGCH285Sa", 20000);
        Log.i("XHS-TEST", "resolved noteId=" + resolved.noteId + " url=" + resolved.noteUrl);
        assertFalse(resolved.noteId.isEmpty());
        assertTrue(resolved.noteUrl.contains("xsec_token"));
    }

    @Test
    public void parsesAndSavesRealLiveNote() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String json = readAsset(context, "live.json");
        Note note = NoteParser.parse(new JSONObject(json), "test://live");
        assertEquals("live", note.type);
        assertEquals(2, note.media.size());

        Downloader.SaveResult result = Downloader.save(
                context, note, json, "test://live",
                message -> Log.i("XHS-TEST", message));
        Log.i("XHS-TEST", "saved dir=" + result.dirPath + " errors=" + result.errors);

        assertEquals(1, result.imageCount);
        assertEquals(1, result.liveVideoCount);
        assertTrue("下载错误：" + result.errors, result.errors.isEmpty());

        String folder = result.dirPath.substring(result.dirPath.lastIndexOf('/') + 1);
        ContentResolver resolver = context.getContentResolver();
        Uri collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
        String[] columns = {
                MediaStore.Downloads.DISPLAY_NAME,
                MediaStore.Downloads.SIZE,
                MediaStore.Downloads.RELATIVE_PATH,
        };
        int count = 0;
        long imageBytes = 0;
        long videoBytes = 0;
        try (Cursor cursor = resolver.query(
                collection, columns,
                MediaStore.Downloads.RELATIVE_PATH + " LIKE ?",
                new String[]{"Download/XHS/" + folder + "%"},
                null)) {
            assertNotNull(cursor);
            while (cursor.moveToNext()) {
                String name = cursor.getString(0);
                long size = cursor.getLong(1);
                String path = cursor.getString(2);
                Log.i("XHS-TEST", "file " + path + name + " " + size + " bytes");
                assertTrue("空文件：" + name, size > 0);
                count++;
                if (name.endsWith(".jpg")) {
                    imageBytes = size;
                } else if (name.endsWith("_live.mp4")) {
                    videoBytes = size;
                }
            }
        }
        assertTrue("保存的文件数量不足：" + count, count >= 4);
        assertTrue("实况图片大小异常：" + imageBytes, imageBytes > 1000000);
        assertTrue("实况视频大小异常：" + videoBytes, videoBytes > 100000);
    }

    @Test
    public void savesOnlySelectedMediaFromLocalServer() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (TinyServer server = new TinyServer()) {
            Note note = new Note();
            note.noteId = "local" + System.currentTimeMillis();
            note.title = "只保存选中项";
            note.type = "album";
            note.media.add(new Note.Media("image", "images/01.jpg",
                    Collections.singletonList(server.url("/one.jpg")), 1, ""));
            note.media.add(new Note.Media("image", "images/02.jpg",
                    Collections.singletonList(server.url("/two.jpg")), 2, ""));

            Downloader.SaveResult result = Downloader.save(
                    context, note, "{}", "test://local",
                    message -> Log.i("XHS-TEST", message),
                    Collections.singletonList(note.media.get(0)));
            Log.i("XHS-TEST", "selected dir=" + result.dirPath + " errors=" + result.errors);

            assertEquals(1, result.imageCount);
            assertTrue("下载错误：" + result.errors, result.errors.isEmpty());

            String folder = result.dirPath.substring(result.dirPath.lastIndexOf('/') + 1);
            ContentResolver resolver = context.getContentResolver();
            Uri collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            int images = 0;
            String first = "";
            try (Cursor cursor = resolver.query(
                    collection,
                    new String[]{MediaStore.Downloads.DISPLAY_NAME},
                    MediaStore.Downloads.RELATIVE_PATH + " LIKE ?",
                    new String[]{"Download/XHS/" + folder + "%"},
                    null)) {
                assertNotNull(cursor);
                while (cursor.moveToNext()) {
                    String name = cursor.getString(0);
                    if (name.endsWith(".jpg")) {
                        images++;
                        first = name;
                    }
                }
            }
            assertEquals("只应保存 1 张图片", 1, images);
            assertEquals("01.jpg", first);
        }
    }

    /** 仅监听本机回环的极简 HTTP 服务，避免测试依赖外部网络。 */
    private static final class TinyServer implements Closeable {
        private final ServerSocket socket;
        private final Thread thread;
        private volatile boolean running = true;
        private static final byte[] BODY = new byte[4096];

        static {
            Arrays.fill(BODY, (byte) 0x5A);
        }

        TinyServer() throws IOException {
            socket = new ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"));
            thread = new Thread(() -> {
                while (running) {
                    try (Socket client = socket.accept()) {
                        client.setSoTimeout(3000);
                        InputStream in = client.getInputStream();
                        ByteArrayOutputStream head = new ByteArrayOutputStream();
                        byte[] buffer = new byte[1024];
                        int read;
                        while ((read = in.read(buffer)) > 0) {
                            head.write(buffer, 0, read);
                            String text = new String(head.toByteArray(),
                                    StandardCharsets.ISO_8859_1);
                            if (text.contains("\r\n\r\n")) {
                                break;
                            }
                        }
                        OutputStream out = client.getOutputStream();
                        String header = "HTTP/1.1 200 OK\r\n"
                                + "Content-Type: image/jpeg\r\n"
                                + "Content-Length: " + BODY.length + "\r\n"
                                + "Connection: close\r\n\r\n";
                        out.write(header.getBytes(StandardCharsets.ISO_8859_1));
                        out.write(BODY);
                        out.flush();
                    } catch (Exception ignored) {
                    }
                }
            }, "tiny-http");
            thread.start();
        }

        String url(String path) {
            return "http://127.0.0.1:" + socket.getLocalPort() + path;
        }

        @Override
        public void close() throws IOException {
            running = false;
            socket.close();
        }
    }
}
