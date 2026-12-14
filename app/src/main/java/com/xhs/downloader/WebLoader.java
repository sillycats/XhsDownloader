package com.xhs.downloader;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 用隐藏的 WebView 打开小红书页面，并轮询页面里的 __INITIAL_STATE__ 拿到数据。
 * 笔记详情和用户主页列表共用同一套加载/诊断逻辑。
 */
final class WebLoader {

    interface NoteCallback {
        void onNote(String json, String pageUrl);

        void onFail(String message);
    }

    interface ProfileCallback {
        void onProfile(String json, String pageUrl);

        void onFail(String message);
    }

    interface MoreCallback {
        void onMore(String json);

        void onNoMore();

        void onFail(String message);
    }

    private interface PageCallback {
        void onSuccess(String json);

        void onFail(String message);
    }

    private interface Check {
        boolean accept(String json);
    }

    private static final String EXTRACT_JS =
            "(function(){try{"
                    + "var s=window.__INITIAL_STATE__;"
                    + "if(!s||!s.note||!s.note.noteDetailMap)return '';"
                    + "var map=s.note.noteDetailMap;"
                    + "for(var k in map){var it=map[k];"
                    + "if(it&&it.note&&it.note.noteId){return JSON.stringify(it.note);}}"
                    + "return '';}catch(e){return '';}})()";

    private static final String PROFILE_JS =
            "(function(){try{"
                    + "var s=window.__INITIAL_STATE__||{};var out=[];var seen={};"
                    + "function pick(o){if(!o)return '';if(typeof o==='string')return o;"
                    + "return o.urlDefault||o.urlPre||o.url||'';}"
                    + "function add(n){if(!n)return;"
                    + "var id=n.id||n.noteId||'';if(!id||seen[id])return;seen[id]=1;"
                    + "var c=n.noteCard||n.card||{};"
                    + "var cover=pick(c.cover)||pick(n.cover);"
                    + "var imgs=c.imageList||n.imageList;"
                    + "if(!cover&&imgs&&imgs.length){var f=imgs[0]||{};cover=pick(f.cover)||pick(f);}"
                    + "var title=c.displayTitle||c.title||n.displayTitle||n.title||'';"
                    + "var type=c.type||n.type||'';"
                    + "var token=n.xsecToken||n.xsec_token||'';"
                    + "out.push({id:String(id),title:String(title),cover:String(cover),"
                    + "type:String(type),xsecToken:String(token)});}"
                    + "function walk(o,depth){if(!o||depth>5)return;"
                    + "if(Object.prototype.toString.call(o)==='[object Array]'){"
                    + "for(var i=0;i<o.length;i++)walk(o[i],depth+1);return;}"
                    + "if(typeof o!=='object')return;"
                    + "if(o.noteCard&&(o.id||o.noteId)){add(o);}"
                    + "for(var k in o){if(k==='noteCard'||k==='card')continue;walk(o[k],depth+1);}}"
                    + "var u=s.user||{};"
                    + "var lists=[u.notes,u.noteList,u.notesList];"
                    + "for(var i=0;i<lists.length;i++){if(lists[i])walk(lists[i],0);}"
                    + "if(!out.length)walk(u,0);"
                    + "try{var as=document.querySelectorAll('a[href*=\"/explore/\"]');"
                    + "for(var j=0;j<as.length;j++){var a=as[j];var href=a.getAttribute('href')||'';"
                    + "var m=href.match(/\\/explore\\/([0-9A-Za-z]+)/);if(!m)continue;"
                    + "var nid=m[1];if(seen[nid])continue;seen[nid]=1;"
                    + "var im=a.querySelector('img');"
                    + "var cv=im?(im.getAttribute('src')||im.getAttribute('data-src')||''):'';"
                    + "var tt=(a.getAttribute('title')||a.innerText||'').replace(/\\s+/g,' ').trim().slice(0,80);"
                    + "var tk='';var tm=href.match(/[?&]xsec_token=([^&]+)/);"
                    + "if(tm){try{tk=decodeURIComponent(tm[1]);}catch(e4){tk=tm[1];}}"
                    + "out.push({id:nid,title:tt,cover:cv,type:'',xsecToken:tk});}}catch(e3){}"
                    + "return JSON.stringify(out);"
                    + "}catch(e){return '[]';}})()";

    /** 把隐藏的 WebView 滚到底部，触发小红书页面自己的无限滚动加载。 */
    private static final String SCROLL_JS =
            "(function(){try{"
                    + "var h=Math.max(document.body?document.body.scrollHeight:0,"
                    + "document.documentElement?document.documentElement.scrollHeight:0);"
                    + "window.scrollTo(0,h);"
                    + "if(document.documentElement)document.documentElement.scrollTop=h;"
                    + "if(document.body)document.body.scrollTop=h;"
                    + "try{var sel=['[class*=\\\"scroll\\\"]','[class*=\\\"list\\\"]',"
                    + "'[class*=\\\"feeds\\\"]'];"
                    + "for(var i=0;i<sel.length;i++){var es=document.querySelectorAll(sel[i]);"
                    + "for(var j=0;j<es.length;j++){var el=es[j];"
                    + "if(el.scrollHeight>el.clientHeight+20)el.scrollTop=el.scrollHeight;}}}catch(e2){}"
                    + "try{window.dispatchEvent(new Event('scroll'));}catch(e3){}"
                    + "return String(h);"
                    + "}catch(e){return '0';}})()";

    private static final String DIAG_JS =
            "(function(){try{"
                    + "var s=window.__INITIAL_STATE__||{};"
                    + "var logged=!!(s.user&&s.user.loggedIn);"
                    + "var nickname='';"
                    + "try{var up=s.user.userPageData||{};var bi=up.basicInfo||{};"
                    + "nickname=bi.nickname||(s.user.userInfo&&s.user.userInfo.nickname)||'';}catch(e2){}"
                    + "var txt=(document.body?document.body.innerText:'').replace(/\\s+/g,' ').slice(0,200);"
                    + "return JSON.stringify({url:location.href,title:document.title,logged:logged,"
                    + "nickname:nickname,text:txt});"
                    + "}catch(e){return '{}'}})()";

    private final Activity activity;
    private final FrameLayout container;
    private final Handler main = new Handler(Looper.getMainLooper());

    private WebView webView;
    private String currentUrl = "";
    private int generation;
    private PageCallback active;

    WebLoader(Activity activity, FrameLayout container) {
        this.activity = activity;
        this.container = container;
    }

    void loadNote(String url, String expectedNoteId, long timeoutMs, NoteCallback callback) {
        start(url, timeoutMs, EXTRACT_JS, "笔记", json -> {
            try {
                JSONObject note = new JSONObject(json);
                String noteId = note.optString("noteId", "");
                if (noteId.isEmpty()) {
                    return false;
                }
                return expectedNoteId == null || expectedNoteId.isEmpty()
                        || expectedNoteId.equals(noteId);
            } catch (Exception e) {
                return false;
            }
        }, new PageCallback() {
            @Override
            public void onSuccess(String json) {
                callback.onNote(json, currentUrl);
            }

            @Override
            public void onFail(String message) {
                callback.onFail(message);
            }
        });
    }

    void loadProfile(String url, long timeoutMs, ProfileCallback callback) {
        final long begin = System.currentTimeMillis();
        start(url, timeoutMs, PROFILE_JS, "用户笔记列表", json -> {
            String value = json.trim();
            if (!value.startsWith("[")) {
                return false;
            }
            if (value.length() > 2) {
                return true;
            }
            // 空列表可能是页面还没渲染完，至少等 8 秒且已停留在主页再接受。
            return currentUrl.contains("/user/profile/")
                    && System.currentTimeMillis() - begin > 8000;
        }, new PageCallback() {
            @Override
            public void onSuccess(String json) {
                callback.onProfile(json, currentUrl);
            }

            @Override
            public void onFail(String message) {
                callback.onFail(message);
            }
        });
    }

    /**
     * 在当前主页里继续向下滚动，等页面追加新笔记。
     * 返回的 JSON 仍是完整列表，调用方按 ID 去重追加即可。
     */
    void loadMoreProfile(int previousCount, long timeoutMs, MoreCallback callback) {
        ensureWebView();
        if (webView == null) {
            callback.onFail("内置浏览器不可用，请重试。");
            return;
        }
        main.removeCallbacksAndMessages(null);
        final int gen = ++generation;
        active = new PageCallback() {
            @Override
            public void onSuccess(String json) {
                callback.onMore(json);
            }

            @Override
            public void onFail(String message) {
                callback.onFail(message);
            }
        };
        final long deadline = System.currentTimeMillis() + timeoutMs;
        final Runnable[] poll = new Runnable[1];

        poll[0] = () -> {
            if (gen != generation || webView == null) {
                return;
            }
            webView.evaluateJavascript(SCROLL_JS, null);
            webView.evaluateJavascript(PROFILE_JS, value -> {
                if (gen != generation || webView == null) {
                    return;
                }
                String json = jsString(value);
                if (countItems(json) > previousCount && !currentUrl.startsWith("about:")) {
                    generation++;
                    PageCallback done = active;
                    active = null;
                    if (done != null) {
                        done.onSuccess(json);
                    }
                    return;
                }
                if (System.currentTimeMillis() >= deadline) {
                    generation++;
                    active = null;
                    callback.onNoMore();
                    return;
                }
                main.postDelayed(poll[0], 1200);
            });
        };

        main.postDelayed(poll[0], 400);
    }

    private static int countItems(String json) {
        if (json == null) {
            return 0;
        }
        try {
            JSONArray array = new JSONArray(json);
            return array.length();
        } catch (Exception e) {
            return 0;
        }
    }

    private void start(String url, long timeoutMs, String extractJs, String pageKind,
                       Check check, PageCallback callback) {
        ensureWebView();
        if (webView == null) {
            callback.onFail("内置浏览器初始化失败，请重试。");
            return;
        }
        main.removeCallbacksAndMessages(null);
        final int gen = ++generation;
        active = callback;
        currentUrl = "";
        final long deadline = System.currentTimeMillis() + timeoutMs;
        final Runnable[] poll = new Runnable[1];

        poll[0] = () -> {
            if (gen != generation || webView == null) {
                return;
            }
            webView.evaluateJavascript(extractJs, value -> {
                if (gen != generation || webView == null) {
                    return;
                }
                String json = jsString(value);
                if (json != null && check.accept(json) && !currentUrl.startsWith("about:")) {
                    generation++;
                    PageCallback done = active;
                    active = null;
                    webView.stopLoading();
                    if (done != null) {
                        done.onSuccess(json);
                    }
                    return;
                }
                if (System.currentTimeMillis() >= deadline) {
                    diagnose(gen, pageKind);
                    return;
                }
                main.postDelayed(poll[0], 800);
            });
        };

        webView.loadUrl(url);
        main.postDelayed(poll[0], 1500);
    }

    private void diagnose(int gen, String pageKind) {
        if (webView == null || gen != generation) {
            return;
        }
        PageCallback callback = active;
        active = null;
        generation++;
        webView.evaluateJavascript(DIAG_JS, value -> {
            String diagJson = jsString(value);
            String url = currentUrl;
            String title = "";
            String nickname = "";
            boolean logged = false;
            String text = "";
            if (diagJson != null) {
                try {
                    JSONObject diag = new JSONObject(diagJson);
                    url = diag.optString("url", url);
                    title = diag.optString("title", "");
                    nickname = diag.optString("nickname", "");
                    logged = diag.optBoolean("logged", false);
                    text = diag.optString("text", "");
                } catch (Exception ignored) {
                }
            }
            if (callback == null) {
                return;
            }

            StringBuilder message = new StringBuilder("未能读取到" + pageKind + "。\n");
            if (url.contains("/login") || (text.contains("登录") && !logged)) {
                message.append("该页面需要登录后查看。请先点「扫码登录」，或从浏览器复制 Cookie 后")
                        .append("点「导入 Cookie」，再重新解析。");
            } else {
                message.append("可能原因：分享链接已过期（xsec_token 失效）、内容已删除或仅自己可见，")
                        .append("或触发了风控。\n建议：回到小红书 App 使用「分享 → 复制链接」重新获取完整链接；")
                        .append("必要时先登录。");
            }
            if (!nickname.isEmpty()) {
                message.append("\n用户：").append(nickname);
            }
            if (!title.isEmpty()) {
                message.append("\n页面标题：").append(title);
            }
            if (!url.isEmpty()) {
                message.append("\n当前地址：").append(url);
            }
            callback.onFail(message.toString());
        });
    }

    void stop() {
        generation++;
        active = null;
        main.removeCallbacksAndMessages(null);
        if (webView != null) {
            webView.stopLoading();
        }
    }

    void destroy() {
        stop();
        if (webView != null) {
            container.removeAllViews();
            try {
                webView.destroy();
            } catch (Exception ignored) {
            }
            webView = null;
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void ensureWebView() {
        if (webView != null) {
            return;
        }
        WebView view = new WebView(activity);
        webView = view;
        container.removeAllViews();
        container.addView(view, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setUserAgentString(buildDesktopUserAgent(activity));
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(view, true);

        view.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap favicon) {
                currentUrl = url == null ? "" : url;
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                currentUrl = url == null ? "" : url;
            }

            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
                if (v != webView) {
                    return true;
                }
                PageCallback callback = active;
                generation++;
                active = null;
                main.removeCallbacksAndMessages(null);
                container.removeAllViews();
                try {
                    v.destroy();
                } catch (Exception ignored) {
                }
                webView = null;
                if (callback != null) {
                    callback.onFail("内置浏览器渲染进程异常退出（设备资源不足或系统 WebView 崩溃），请重试。");
                }
                return true;
            }
        });
    }

    /** 用 WebView 真实版本号构造桌面 UA，避免 UA 与内核版本不一致。 */
    static String buildDesktopUserAgent(Activity activity) {
        String defaultUa = WebSettings.getDefaultUserAgent(activity);
        Matcher matcher = Pattern.compile("Chrome/(\\d+)").matcher(defaultUa);
        String major = matcher.find() ? matcher.group(1) : "131";
        return "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                + "AppleWebKit/537.36 (KHTML, like Gecko) "
                + "Chrome/" + major + ".0.0.0 Safari/537.36";
    }

    private static String jsString(String value) {
        if (value == null || "null".equals(value) || "undefined".equals(value)) {
            return null;
        }
        try {
            Object parsed = new JSONTokener(value).nextValue();
            if (parsed instanceof String) {
                return (String) parsed;
            }
            if (parsed instanceof JSONObject) {
                return parsed.toString();
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
