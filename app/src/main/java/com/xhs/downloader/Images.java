package com.xhs.downloader;

import android.graphics.drawable.ColorDrawable;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;

/** 缩略图加载：小红书图床要求带 Referer，否则可能 403。 */
final class Images {

    private Images() {
    }

    static GlideUrl url(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.startsWith("//")) {
            value = "https:" + value;
        }
        LazyHeaders headers = new LazyHeaders.Builder()
                .addHeader("Referer", "https://www.xiaohongshu.com/")
                .addHeader("User-Agent", ShareLink.DESKTOP_UA)
                .build();
        return new GlideUrl(value, headers);
    }

    static void clear(ImageView view) {
        Glide.with(view).clear(view);
    }

    static void load(ImageView view, String raw) {
        int placeholder = ContextCompat.getColor(view.getContext(), R.color.thumb_bg);
        if (raw == null || raw.trim().isEmpty()) {
            view.setImageDrawable(new ColorDrawable(placeholder));
            return;
        }
        Glide.with(view)
                .load(url(raw))
                .placeholder(new ColorDrawable(placeholder))
                .error(new ColorDrawable(placeholder))
                .centerCrop()
                .into(view);
    }
}
