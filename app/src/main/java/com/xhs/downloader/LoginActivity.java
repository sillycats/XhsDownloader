package com.xhs.downloader;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 在 App 内打开小红书网页登录页，登录成功后 Cookie 会留在 WebView 中。 */
public class LoginActivity extends AppCompatActivity {

    private static final String LOGIN_JS =
            "(function(){try{"
                    + "var s=window.__INITIAL_STATE__;"
                    + "if(!s||!s.user)return '0';"
                    + "if(s.user.loggedIn===true)return '1';"
                    + "var i=s.user.userInfo||{};"
                    + "return (i.userId||i.nickname)?'1':'0';"
                    + "}catch(e){return '0'}})()";

    private WebView webView;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean finished;

    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            if (finished || webView == null) {
                return;
            }
            webView.evaluateJavascript(LOGIN_JS, value -> {
                if (value != null && value.replace("\"", "").trim().equals("1")) {
                    complete(true);
                } else {
                    main.postDelayed(poll, 1500);
                }
            });
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        webView = findViewById(R.id.loginWebView);
        findViewById(R.id.btnDone).setOnClickListener(v -> complete(false));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setUserAgentString(buildDesktopUserAgent());
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                main.postDelayed(poll, 1200);
            }
        });

        webView.loadUrl("https://www.xiaohongshu.com/login");
    }

    private String buildDesktopUserAgent() {
        String defaultUa = WebSettings.getDefaultUserAgent(this);
        Matcher matcher = Pattern.compile("Chrome/(\\d+)").matcher(defaultUa);
        String major = matcher.find() ? matcher.group(1) : "131";
        return "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                + "AppleWebKit/537.36 (KHTML, like Gecko) "
                + "Chrome/" + major + ".0.0.0 Safari/537.36";
    }

    private void complete(boolean loggedIn) {
        if (finished) {
            return;
        }
        finished = true;
        main.removeCallbacks(poll);
        CookieManager.getInstance().flush();
        if (loggedIn) {
            Toast.makeText(this, "登录成功，Cookie 已保存", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
        } else {
            setResult(RESULT_CANCELED);
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        main.removeCallbacks(poll);
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
        }
        super.onDestroy();
    }
}
