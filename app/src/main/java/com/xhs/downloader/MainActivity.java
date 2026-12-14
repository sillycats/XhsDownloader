package com.xhs.downloader;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import org.json.JSONObject;

import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 首页：识别分享链接，解析后先进入预览，不自动下载。 */
public class MainActivity extends AppCompatActivity {

    private static final long NOTE_TIMEOUT_MS = 60000;

    private EditText input;
    private TextView statusText;
    private ProgressBar progress;
    private MaterialButton btnParse;
    private MaterialButton btnLogin;
    private MaterialButton btnCookie;
    private MaterialButton btnPaste;
    private MaterialButton btnClear;
    private MaterialButton btnRetry;
    private String lastParseText = "";

    private WebLoader webLoader;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final StringBuilder logBuilder = new StringBuilder();

    private boolean busy;
    private ActivityResultLauncher<Intent> loginLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        input = findViewById(R.id.input);
        statusText = findViewById(R.id.statusText);
        progress = findViewById(R.id.progress);
        btnParse = findViewById(R.id.btnParse);
        btnLogin = findViewById(R.id.btnLogin);
        btnCookie = findViewById(R.id.btnCookie);
        btnPaste = findViewById(R.id.btnPaste);
        btnClear = findViewById(R.id.btnClear);
        btnRetry = findViewById(R.id.btnRetry);

        webLoader = new WebLoader(this, findViewById(R.id.webContainer));

        btnParse.setOnClickListener(v -> onParseClicked());
        btnLogin.setOnClickListener(v -> loginLauncher.launch(new Intent(this, LoginActivity.class)));
        btnCookie.setOnClickListener(v -> showCookieDialog());
        btnPaste.setOnClickListener(v -> pasteFromClipboard());
        btnClear.setOnClickListener(v -> clearInput());
        btnRetry.setOnClickListener(v -> retryParse());
        findViewById(R.id.btnTheme).setOnClickListener(v -> showThemeDialog());
        TextView footerVersion = findViewById(R.id.footerVersion);
        footerVersion.setText("版本：" + BuildConfig.VERSION_NAME
                + "（" + BuildConfig.VERSION_CODE + "）");
        findViewById(R.id.footerEmail).setOnClickListener(v -> sendEmail());

        loginLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        logLine("登录状态已保存，可以重新解析。");
                    }
                });
    }

    private void onParseClicked() {
        if (busy) {
            return;
        }
        String text = input.getText() == null ? "" : input.getText().toString().trim();
        if (text.isEmpty()) {
            toast("请先粘贴小红书分享文案或链接");
            return;
        }
        if (!Network.isOnline(this)) {
            toast("当前无网络连接，请检查网络后重试");
            return;
        }
        startParse(text);
    }

    private void retryParse() {
        if (busy) {
            return;
        }
        String text = input.getText() == null ? "" : input.getText().toString().trim();
        if (text.isEmpty()) {
            text = lastParseText;
        }
        if (text.isEmpty()) {
            toast("请先粘贴小红书分享文案或链接");
            return;
        }
        startParse(text);
    }

    private void startParse(String text) {
        lastParseText = text;
        if (btnRetry != null) {
            btnRetry.setVisibility(View.GONE);
        }
        setBusy(true);
        logBuilder.setLength(0);
        statusText.setText("");
        logLine("① 正在识别分享链接…");

        io.execute(() -> {
            try {
                ShareLink.Resolved resolved = ShareLink.resolve(text, 20000);
                main.post(() -> onResolved(resolved));
            } catch (Exception e) {
                main.post(() -> fail("链接识别失败：" + Errors.friendly(e)));
            }
        });
    }

    private void onResolved(ShareLink.Resolved resolved) {
        if (!resolved.warning.isEmpty()) {
            logLine("提示：" + resolved.warning);
        }
        if (ShareLink.TYPE_PROFILE.equals(resolved.type)) {
            logLine("② 已识别为用户主页，正在打开笔记列表…");
            setBusy(false);
            Intent intent = new Intent(this, ProfileActivity.class);
            intent.putExtra(ProfileActivity.EXTRA_PROFILE_URL, resolved.profileUrl);
            intent.putExtra(ProfileActivity.EXTRA_XSEC_SOURCE, resolved.xsecSource);
            startActivity(intent);
            logLine("请在用户笔记页勾选要保存的笔记，再点「解析选中」。");
            return;
        }

        logLine("② 正在用内置浏览器打开笔记页（需要几秒到几十秒）…");
        webLoader.loadNote(resolved.noteUrl, resolved.noteId, NOTE_TIMEOUT_MS,
                new WebLoader.NoteCallback() {
                    @Override
                    public void onNote(String json, String pageUrl) {
                        parseNote(json, resolved);
                    }

                    @Override
                    public void onFail(String message) {
                        fail(message);
                    }
                });
    }

    private void parseNote(String json, ShareLink.Resolved resolved) {
        io.execute(() -> {
            try {
                JSONObject object = new JSONObject(json);
                Note note = NoteParser.parse(object, resolved.noteUrl);
                if (note.noteId.isEmpty()) {
                    note.noteId = resolved.noteId;
                }
                Session.Entry entry = new Session.Entry(note, object.toString(2), resolved.noteUrl);
                main.post(() -> {
                    Session.set(Collections.singletonList(entry));
                    setBusy(false);
                    if (btnRetry != null) {
                        btnRetry.setVisibility(View.GONE);
                    }
                    logLine("③ 已解析：" + note.displayTitle());
                    logLine("正在打开预览，确认内容后再点保存。");
                    startActivity(new Intent(this, PreviewActivity.class));
                });
            } catch (Exception e) {
                main.post(() -> fail("解析失败：" + Errors.friendly(e)));
            }
        });
    }

    private void fail(String message) {
        setBusy(false);
        logLine("❌ " + message);
        if (btnRetry != null) {
            btnRetry.setVisibility(lastParseText.isEmpty() ? View.GONE : View.VISIBLE);
        }
        toast("解析失败，请查看运行状态");
    }

    private void logLine(String message) {
        if (logBuilder.length() > 0) {
            logBuilder.append('\n');
        }
        logBuilder.append(message);
        statusText.setText(logBuilder.toString());
        statusText.post(() -> {
            View parent = (View) statusText.getParent();
            if (parent != null) {
                parent.requestLayout();
            }
        });
    }

    private void pasteFromClipboard() {
        ClipboardManager manager = getSystemService(ClipboardManager.class);
        ClipData clip = manager == null ? null : manager.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            toast("剪贴板为空");
            return;
        }
        CharSequence text = clip.getItemAt(0).coerceToText(this);
        String value = text == null ? "" : text.toString();
        if (value.trim().isEmpty()) {
            toast("剪贴板为空");
            return;
        }
        input.setText(value);
        input.setSelection(input.getText().length());
        input.requestFocus();
    }

    private void clearInput() {
        input.setText("");
        input.requestFocus();
    }

    private void sendEmail() {
        Intent intent = new Intent(Intent.ACTION_SENDTO,
                Uri.parse("mailto:3679265780@qq.com"));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            toast("未找到可发送邮件的应用");
        }
    }

    private void setBusy(boolean value) {
        busy = value;
        progress.setVisibility(value ? View.VISIBLE : View.GONE);
        btnParse.setEnabled(!value);
        btnLogin.setEnabled(!value);
        btnCookie.setEnabled(!value);
        btnPaste.setEnabled(!value);
        btnClear.setEnabled(!value);
        input.setEnabled(!value);
    }

    private void showThemeDialog() {
        String current = ThemeManager.getMode(this);
        new AlertDialog.Builder(this)
                .setTitle("主题")
                .setSingleChoiceItems(ThemeManager.LABELS, ThemeManager.indexOf(current),
                        (dialog, which) -> {
                            dialog.dismiss();
                            String mode = ThemeManager.VALUES[which];
                            if (!mode.equals(ThemeManager.getMode(this))) {
                                ThemeManager.setMode(this, mode);
                            }
                        })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showCookieDialog() {
        final CookieManager cookies = CookieManager.getInstance();
        String current = cookies.getCookie("https://www.xiaohongshu.com");

        View content = LayoutInflater.from(this).inflate(R.layout.dialog_cookie, null);
        final EditText edit = content.findViewById(R.id.cookieInput);
        ScrollView scroll = content.findViewById(R.id.cookieScroll);
        View body = content.findViewById(R.id.cookieBody);
        if (current != null) {
            edit.setText(current);
        }

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int dialogWidth = Math.min((int) (metrics.widthPixels * 0.92f), dpToPx(560));

        // 先按内容宽度测量说明 + 输入区，再把滚动区域限制在屏幕允许的范围内。
        int bodyWidth = Math.max(dpToPx(200), dialogWidth - dpToPx(40));
        body.measure(
                View.MeasureSpec.makeMeasureSpec(bodyWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int scrollHeight = CookieDialogSizing.scrollHeight(
                body.getMeasuredHeight(), metrics.heightPixels, metrics.density);
        ViewGroup.LayoutParams scrollParams = scroll.getLayoutParams();
        scrollParams.height = scrollHeight;
        scroll.setLayoutParams(scrollParams);

        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(content);
        dialog.setCanceledOnTouchOutside(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            WindowManager.LayoutParams params = window.getAttributes();
            params.width = dialogWidth;
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            window.setAttributes(params);
            window.setDimAmount(0.45f);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }

        content.findViewById(R.id.btnCookieCancel).setOnClickListener(v -> dialog.dismiss());
        content.findViewById(R.id.btnCookieClear).setOnClickListener(v -> {
            cookies.removeAllCookies(null);
            cookies.flush();
            logLine("已清除 WebView Cookie。");
            toast("Cookie 已清除");
        });
        content.findViewById(R.id.btnCookieSave).setOnClickListener(v -> {
            String text = edit.getText().toString().trim();
            if (text.isEmpty()) {
                toast("Cookie 为空");
                return;
            }
            int count = 0;
            for (String part : text.split(";")) {
                String pair = part.trim();
                if (pair.isEmpty() || !pair.contains("=")) {
                    continue;
                }
                cookies.setCookie("https://www.xiaohongshu.com",
                        pair + "; Domain=.xiaohongshu.com; Path=/");
                count++;
            }
            cookies.flush();
            logLine("已导入 " + count + " 个 Cookie。");
            toast("Cookie 已保存");
            dialog.dismiss();
        });

        dialog.show();
    }

    private int dpToPx(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        if (webLoader != null) {
            webLoader.destroy();
        }
        io.shutdownNow();
        super.onDestroy();
    }
}
