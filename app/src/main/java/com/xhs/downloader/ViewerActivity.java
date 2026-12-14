package com.xhs.downloader;

import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 全屏查看图片 / 播放视频，实况图可切换播放关联视频。 */
public class ViewerActivity extends AppCompatActivity {

    private List<PreviewItems.Item> items;
    private int index;
    private PreviewItems.Item current;

    private ZoomImageView zoomImage;
    private VideoView videoView;
    private ProgressBar loading;
    private TextView counter;
    private TextView itemTitle;
    private TextView btnPrev;
    private TextView btnNext;
    private TextView btnLive;
    private TextView btnSelect;
    private TextView btnCopy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_viewer);

        items = Session.viewerItems();
        if (items.isEmpty()) {
            items = PreviewItems.from(Session.entries());
        }
        if (items.isEmpty()) {
            finish();
            return;
        }
        index = getIntent().getIntExtra(PreviewActivity.EXTRA_INDEX, 0);
        if (index < 0 || index >= items.size()) {
            index = 0;
        }

        zoomImage = findViewById(R.id.zoomImage);
        videoView = findViewById(R.id.videoView);
        loading = findViewById(R.id.loading);
        counter = findViewById(R.id.counter);
        itemTitle = findViewById(R.id.itemTitle);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        btnLive = findViewById(R.id.btnLive);
        btnSelect = findViewById(R.id.btnSelect);
        btnCopy = findViewById(R.id.btnCopy);

        findViewById(R.id.btnClose).setOnClickListener(v -> finish());
        btnPrev.setOnClickListener(v -> show(index - 1));
        btnNext.setOnClickListener(v -> show(index + 1));
        btnLive.setOnClickListener(v -> {
            if (current != null) {
                playVideo(current.videoUrls, 0);
            }
        });
        btnSelect.setOnClickListener(v -> {
            if (current != null) {
                current.setSelected(!current.isSelected());
                updateSelectButton();
            }
        });
        btnCopy.setOnClickListener(v -> copyCurrentLinks());

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        show(index);
    }

    private void show(int position) {
        if (items.isEmpty()) {
            return;
        }
        index = Math.max(0, Math.min(items.size() - 1, position));
        current = items.get(index);

        stopVideo();
        loading.setVisibility(View.GONE);
        counter.setText((index + 1) + " / " + items.size());
        itemTitle.setText(current.noteTitle + " · " + current.label);
        updateSelectButton();

        btnPrev.setAlpha(index > 0 ? 1f : 0.35f);
        btnPrev.setEnabled(index > 0);
        btnNext.setAlpha(index < items.size() - 1 ? 1f : 0.35f);
        btnNext.setEnabled(index < items.size() - 1);

        boolean isVideo = PreviewItems.KIND_VIDEO.equals(current.kind);
        boolean hasLive = current.live && !current.videoUrls.isEmpty();
        btnLive.setVisibility(hasLive ? View.VISIBLE : View.GONE);

        if (isVideo) {
            zoomImage.setVisibility(View.GONE);
            if (current.videoUrls.isEmpty()) {
                zoomImage.setVisibility(View.VISIBLE);
                Toast.makeText(this, "没有找到视频地址", Toast.LENGTH_SHORT).show();
            } else {
                playVideo(current.videoUrls, 0);
            }
        } else {
            zoomImage.setVisibility(View.VISIBLE);
            videoView.setVisibility(View.GONE);
            zoomImage.setImageDrawable(null);
            loadImage();
        }
    }

    /** 复制当前查看项的原始媒体链接（实况图会同时复制静态帧与实况视频）。 */
    private void copyCurrentLinks() {
        if (current == null) {
            return;
        }
        String text = PreviewLinks.textOf(current);
        if (text.isEmpty()) {
            Toast.makeText(this, "当前内容没有可用链接", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!ClipboardText.copy(this, "小红书媒体链接", text)) {
            Toast.makeText(this, "复制失败，请稍后重试", Toast.LENGTH_SHORT).show();
            return;
        }
        int count = PreviewLinks.of(current).size();
        Toast.makeText(this, "已复制 " + count + " 条链接", Toast.LENGTH_SHORT).show();
    }

    private void updateSelectButton() {
        if (btnSelect == null || current == null) {
            return;
        }
        boolean selected = current.isSelected();
        btnSelect.setText(selected ? "已选 ✓" : "选择");
        btnSelect.setAlpha(selected ? 1f : 0.8f);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSelectButton();
    }

    private void loadImage() {
        if (current == null || current.imageUrls.isEmpty()) {
            return;
        }
        loading.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(Images.url(current.imageUrls.get(0)))
                .dontAnimate()
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, Object model,
                                                Target<Drawable> target, boolean isFirstResource) {
                        loading.setVisibility(View.GONE);
                        Toast.makeText(ViewerActivity.this, "图片加载失败", Toast.LENGTH_SHORT).show();
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(Drawable resource, Object model,
                                                   Target<Drawable> target, DataSource dataSource,
                                                   boolean isFirstResource) {
                        loading.setVisibility(View.GONE);
                        return false;
                    }
                })
                .into(zoomImage);
    }

    private void playVideo(List<String> urls, int attempt) {
        if (urls == null || attempt >= urls.size()) {
            loading.setVisibility(View.GONE);
            stopVideo();
            Toast.makeText(this, "视频播放失败", Toast.LENGTH_LONG).show();
            return;
        }
        loading.setVisibility(View.VISIBLE);
        videoView.setVisibility(View.VISIBLE);
        zoomImage.setVisibility(View.GONE);
        btnLive.setVisibility(View.GONE);

        Map<String, String> headers = new HashMap<>();
        headers.put("Referer", "https://www.xiaohongshu.com/");
        headers.put("User-Agent", ShareLink.DESKTOP_UA);
        try {
            videoView.setVideoURI(Uri.parse(urls.get(attempt)), headers);
        } catch (Exception e) {
            playVideo(urls, attempt + 1);
            return;
        }
        MediaController controller = new MediaController(this);
        controller.setAnchorView(videoView);
        videoView.setMediaController(controller);
        videoView.setOnPreparedListener(mp -> {
            loading.setVisibility(View.GONE);
            mp.setLooping(false);
            videoView.start();
        });
        videoView.setOnErrorListener((mp, what, extra) -> {
            loading.setVisibility(View.GONE);
            try {
                videoView.stopPlayback();
            } catch (Exception ignored) {
            }
            playVideo(urls, attempt + 1);
            return true;
        });
        videoView.setOnCompletionListener(mp -> {
            if (current != null && current.live) {
                showImage();
            }
        });
    }

    private void showImage() {
        if (current == null) {
            return;
        }
        stopVideo();
        zoomImage.setVisibility(View.VISIBLE);
        btnLive.setVisibility(current.live && !current.videoUrls.isEmpty()
                ? View.VISIBLE : View.GONE);
        zoomImage.reset();
    }

    private void stopVideo() {
        try {
            if (videoView.isPlaying()) {
                videoView.pause();
            }
            videoView.stopPlayback();
        } catch (Exception ignored) {
        }
        videoView.setVisibility(View.GONE);
        videoView.setMediaController(null);
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            if (videoView.isPlaying()) {
                videoView.pause();
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        try {
            videoView.stopPlayback();
        } catch (Exception ignored) {
        }
        zoomImage.setImageDrawable(null);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        super.onDestroy();
    }
}
