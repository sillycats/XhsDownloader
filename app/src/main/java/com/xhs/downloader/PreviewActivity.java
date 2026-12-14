package com.xhs.downloader;

import android.Manifest;
import android.app.DownloadManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 解析结果预览：先看缩略图，再由用户确认保存。 */
public class PreviewActivity extends AppCompatActivity {

    static final String EXTRA_INDEX = "viewer_index";

    private static final int REQ_STORAGE = 2001;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private List<Session.Entry> entries;
    private List<PreviewItems.Item> items;
    private TextView titleText;
    private TextView subtitleText;
    private TextView noteInfo;
    private TextView busyText;
    private TextView emptyText;
    private View busyOverlay;
    private MaterialButton btnSave;
    private MaterialButton btnOpenDir;
    private MaterialButton btnCopyLinks;
    private TextView btnCopyAll;
    private TextView selectionText;
    private TextView btnSelectAll;
    private View selectionBar;
    private PreviewAdapter adapter;

    private boolean saving;
    private boolean pendingSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preview);

        entries = Session.entries();
        if (entries.isEmpty()) {
            Toast.makeText(this, "没有可预览的笔记，请重新解析", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        items = PreviewItems.from(entries);
        Session.setViewerItems(items);

        titleText = findViewById(R.id.titleText);
        subtitleText = findViewById(R.id.subtitleText);
        noteInfo = findViewById(R.id.noteInfo);
        busyText = findViewById(R.id.busyText);
        emptyText = findViewById(R.id.emptyText);
        busyOverlay = findViewById(R.id.busyOverlay);
        btnSave = findViewById(R.id.btnSave);
        btnOpenDir = findViewById(R.id.btnOpenDir);
        btnCopyLinks = findViewById(R.id.btnCopyLinks);
        selectionBar = findViewById(R.id.selectionBar);
        selectionText = findViewById(R.id.selectionText);
        btnSelectAll = findViewById(R.id.btnSelectAll);
        btnCopyAll = findViewById(R.id.btnCopyAll);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> requestSave());
        btnOpenDir.setOnClickListener(v -> openDownloads());
        btnCopyLinks.setOnClickListener(v -> copySelectedLinks());
        btnCopyAll.setOnClickListener(v -> copyAllLinks());
        btnSelectAll.setOnClickListener(v -> toggleSelectAll());

        RecyclerView grid = findViewById(R.id.grid);
        grid.setLayoutManager(new GridLayoutManager(this, 3));
        adapter = new PreviewAdapter(items, entries.size() > 1, new OnItemAction() {
            @Override
            public void onToggle(int position) {
                toggleItem(position);
            }

            @Override
            public void onView(int position) {
                openViewer(position);
            }

            @Override
            public void onCopyLink(int position) {
                copyItemLink(position);
            }
        });
        grid.setAdapter(adapter);

        emptyText.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        fillHeader();
        updateSelectionUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
            updateSelectionUi();
        }
    }

    private void toggleItem(int position) {
        if (position < 0 || position >= items.size()) {
            return;
        }
        PreviewItems.Item item = items.get(position);
        item.setSelected(!item.isSelected());
        adapter.notifyItemChanged(position);
        updateSelectionUi();
    }

    private void toggleSelectAll() {
        if (items.isEmpty()) {
            return;
        }
        boolean selectAll = !PreviewSelection.allSelected(items);
        for (PreviewItems.Item item : items) {
            item.setSelected(selectAll);
        }
        adapter.notifyDataSetChanged();
        updateSelectionUi();
    }

    private void updateSelectionUi() {
        if (selectionBar == null) {
            return;
        }
        int total = items.size();
        int selected = PreviewSelection.selectedCount(items);
        selectionBar.setVisibility(total == 0 ? View.GONE : View.VISIBLE);
        selectionText.setText("已选择 " + selected + " / " + total);
        btnSelectAll.setText(PreviewSelection.allSelected(items) ? "取消全选" : "全选");
        btnCopyLinks.setEnabled(total > 0 && !saving);
        btnCopyAll.setEnabled(total > 0 && !saving);
        btnCopyAll.setAlpha(total > 0 ? 1f : 0.4f);
        if (total == 0) {
            btnSave.setText(entries.size() > 1
                    ? "保存全部 (" + entries.size() + " 条)"
                    : "保存到手机");
        } else {
            btnSave.setText("保存选中 (" + selected + ")");
        }
    }

    /** 复制勾选项的原始媒体链接，支持多选批量复制。 */
    private void copySelectedLinks() {
        if (saving) {
            return;
        }
        if (items.isEmpty()) {
            Toast.makeText(this, "这条笔记没有可复制的媒体链接", Toast.LENGTH_SHORT).show();
            return;
        }
        List<PreviewItems.Item> chosen = PreviewLinks.selected(items);
        if (chosen.isEmpty()) {
            Toast.makeText(this, "请先勾选要复制链接的内容", Toast.LENGTH_SHORT).show();
            return;
        }
        int count = copyLinks(chosen);
        if (count > 0) {
            Toast.makeText(this, "已复制 " + count + " 条链接", Toast.LENGTH_SHORT).show();
        }
    }

    /** 复制全部内容的链接，不受勾选状态影响。 */
    private void copyAllLinks() {
        if (saving) {
            return;
        }
        if (items.isEmpty()) {
            Toast.makeText(this, "这条笔记没有可复制的媒体链接", Toast.LENGTH_SHORT).show();
            return;
        }
        int count = copyLinks(new ArrayList<>(items));
        if (count > 0) {
            Toast.makeText(this, "已复制全部 " + count + " 条链接", Toast.LENGTH_SHORT).show();
        }
    }

    /** 长按缩略图时复制当前项的链接。 */
    private void copyItemLink(int position) {
        if (saving || position < 0 || position >= items.size()) {
            return;
        }
        List<PreviewItems.Item> chosen = new ArrayList<>();
        chosen.add(items.get(position));
        int count = copyLinks(chosen);
        if (count > 0) {
            Toast.makeText(this, "已复制该内容 " + count + " 条链接", Toast.LENGTH_SHORT).show();
        }
    }

    private int copyLinks(List<PreviewItems.Item> chosen) {
        String text = PreviewLinks.textOf(chosen);
        if (text.isEmpty()) {
            Toast.makeText(this, "选中的内容没有可用链接", Toast.LENGTH_SHORT).show();
            return 0;
        }
        if (!ClipboardText.copy(this, "小红书媒体链接", text)) {
            Toast.makeText(this, "复制失败，请稍后重试", Toast.LENGTH_SHORT).show();
            return 0;
        }
        return PreviewLinks.countOf(chosen);
    }

    private void fillHeader() {
        if (entries.size() == 1) {
            Note note = entries.get(0).note;
            titleText.setText(note.displayTitle());
            subtitleText.setText(note.typeLabel()
                    + (note.authorName.isEmpty() ? "" : " · " + note.authorName));

            StringBuilder info = new StringBuilder();
            info.append(note.typeLabel());
            if (!note.authorName.isEmpty()) {
                info.append(" · ").append(note.authorName);
            }
            if (!note.publishTimeText().isEmpty()) {
                info.append("\n发布时间：").append(note.publishTimeText());
            }
            int images = 0;
            int lives = 0;
            boolean video = false;
            for (Note.Media media : note.media) {
                switch (media.kind) {
                    case "image":
                        images++;
                        break;
                    case "live_video":
                        lives++;
                        break;
                    case "video":
                        video = true;
                        break;
                    default:
                        break;
                }
            }
            StringBuilder counts = new StringBuilder();
            if (video) {
                counts.append("视频 1 个");
            }
            if (images > 0) {
                appendCount(counts, images + " 张图片");
            }
            if (lives > 0) {
                appendCount(counts, lives + " 段实况视频");
            }
            if (counts.length() == 0) {
                counts.append("纯文字笔记");
            }
            info.append("\n").append(counts);
            info.append("\n点击缩略图勾选 / 取消，点「查看」全屏浏览；长按缩略图可复制该项链接；"
                    + "「复制链接」按勾选批量复制，「复制全部」复制所有媒体链接。保存时只下载勾选的内容。");
            noteInfo.setText(info.toString());
        } else {
            titleText.setText("已解析 " + entries.size() + " 条笔记");
            subtitleText.setText("共 " + items.size() + " 个媒体");
            noteInfo.setText("这些笔记已全部解析完成。点击缩略图勾选 / 取消，"
                    + "支持「全选 / 取消全选」与「复制全部」；长按缩略图复制该项链接。\n"
                    + "「复制链接」按勾选批量复制，保存时只下载勾选的内容到 Download/XHS。");
        }
    }

    private static void appendCount(StringBuilder builder, String text) {
        if (builder.length() > 0) {
            builder.append("，");
        }
        builder.append(text);
    }

    private void requestSave() {
        if (saving) {
            return;
        }
        if (!items.isEmpty() && !Network.isOnline(this)) {
            Toast.makeText(this, "当前无网络连接，请检查网络后重试", Toast.LENGTH_LONG).show();
            return;
        }
        if (!items.isEmpty() && PreviewSelection.selectedCount(items) == 0) {
            Toast.makeText(this, "请先勾选要保存的内容", Toast.LENGTH_SHORT).show();
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingSave = true;
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE);
            return;
        }
        saveSelected();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (pendingSave) {
                    pendingSave = false;
                    saveSelected();
                }
            } else {
                pendingSave = false;
                Toast.makeText(this, "未授予存储权限，无法保存文件", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void saveSelected() {
        if (saving) {
            return;
        }
        final List<Session.Entry> all = new ArrayList<>(entries);
        final Map<Integer, List<Note.Media>> selected = PreviewSelection.mediaByNote(items);
        final boolean metadataOnly = items.isEmpty();
        if (!metadataOnly && selected.isEmpty()) {
            Toast.makeText(this, "请先勾选要保存的内容", Toast.LENGTH_SHORT).show();
            return;
        }
        saving = true;
        setBusy(true, "正在保存…");
        final int total = metadataOnly ? all.size() : selected.size();
        io.execute(() -> {
            int savedNotes = 0;
            int mediaFiles = 0;
            int progress = 0;
            List<String> errors = new ArrayList<>();
            for (int i = 0; i < all.size(); i++) {
                if (!metadataOnly && !selected.containsKey(i)) {
                    continue;
                }
                progress++;
                Session.Entry entry = all.get(i);
                final String prefix = total > 1
                        ? "(" + progress + "/" + total + ") " : "";
                main.post(() -> busyText.setText(prefix + "正在保存：" + entry.note.displayTitle()));
                try {
                    List<Note.Media> filter = metadataOnly ? null : selected.get(i);
                    Downloader.SaveResult result = Downloader.save(
                            this, entry.note, entry.rawJson, entry.sourceUrl,
                            message -> main.post(() -> busyText.setText(prefix + message)),
                            filter);
                    mediaFiles += result.imageCount + result.liveVideoCount;
                    if (result.hasVideo) {
                        mediaFiles++;
                    }
                    if (result.hasCover) {
                        mediaFiles++;
                    }
                    savedNotes++;
                    if (!result.errors.isEmpty()) {
                        errors.add(result.title + "：" + result.errors.size() + " 个文件失败");
                    }
                } catch (Exception e) {
                    errors.add(entry.note.displayTitle() + "：" + Errors.friendly(e));
                }
            }
            final int notes = savedNotes;
            final int files = mediaFiles;
            main.post(() -> {
                saving = false;
                setBusy(false, "");
                showSaveResult(notes, files, errors);
            });
        });
    }

    private void showSaveResult(int notes, int files, List<String> errors) {
        StringBuilder message = new StringBuilder();
        message.append("已保存 ").append(notes).append(" 条笔记")
                .append(files > 0 ? "，" + files + " 个媒体文件" : "")
                .append("。\n位置：Download/XHS");
        if (!errors.isEmpty()) {
            message.append("\n\n以下内容未完全保存：");
            int limit = Math.min(errors.size(), 5);
            for (int i = 0; i < limit; i++) {
                message.append("\n· ").append(errors.get(i));
            }
            if (errors.size() > limit) {
                message.append("\n…共 ").append(errors.size()).append(" 条");
            }
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(errors.isEmpty() ? "保存完成" : "部分保存完成")
                .setMessage(message.toString())
                .setPositiveButton("打开下载目录", (dialog, which) -> openDownloads())
                .setNegativeButton("关闭", null);
        if (!errors.isEmpty()) {
            builder.setNeutralButton("重试", (dialog, which) -> saveSelected());
        }
        builder.show();
        Toast.makeText(this, "已保存到 Download/XHS", Toast.LENGTH_SHORT).show();
    }

    private void setBusy(boolean busy, String text) {
        busyOverlay.setVisibility(busy ? View.VISIBLE : View.GONE);
        busyText.setText(text);
        btnSave.setEnabled(!busy);
        btnOpenDir.setEnabled(!busy);
        btnCopyLinks.setEnabled(!busy);
        btnCopyAll.setEnabled(!busy);
        btnCopyAll.setAlpha(busy ? 0.4f : 1f);
    }

    private void openViewer(int position) {
        if (position < 0 || position >= items.size()) {
            return;
        }
        Session.setViewerItems(items);
        Intent intent = new Intent(this, ViewerActivity.class);
        intent.putExtra(EXTRA_INDEX, position);
        startActivity(intent);
    }

    private void openDownloads() {
        try {
            Intent intent = new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "文件位于 Download/XHS 目录", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        io.shutdownNow();
        super.onDestroy();
    }

    private interface OnItemAction {
        void onToggle(int position);

        void onView(int position);

        void onCopyLink(int position);
    }

    private static final class PreviewAdapter extends RecyclerView.Adapter<PreviewAdapter.VH> {

        private final List<PreviewItems.Item> items;
        private final boolean showNoteTitle;
        private final OnItemAction listener;

        PreviewAdapter(List<PreviewItems.Item> items, boolean showNoteTitle, OnItemAction listener) {
            this.items = items;
            this.showNoteTitle = showNoteTitle;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_preview_media, parent, false);
            return new VH(view, listener);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            PreviewItems.Item item = items.get(position);
            Images.load(holder.thumb, item.thumbUrl);
            holder.playIcon.setVisibility(
                    PreviewItems.KIND_VIDEO.equals(item.kind) ? View.VISIBLE : View.GONE);
            holder.liveBadge.setVisibility(item.live ? View.VISIBLE : View.GONE);
            holder.indexBadge.setText(String.format(Locale.US, "%02d", position + 1));
            holder.caption.setText(item.label);
            holder.noteTitle.setVisibility(showNoteTitle ? View.VISIBLE : View.GONE);
            holder.noteTitle.setText(item.noteTitle);
            boolean selected = item.isSelected();
            holder.checkBadge.setVisibility(selected ? View.VISIBLE : View.GONE);
            holder.selectBorder.setVisibility(selected ? View.VISIBLE : View.GONE);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @Override
        public void onViewRecycled(@NonNull VH holder) {
            Images.clear(holder.thumb);
            super.onViewRecycled(holder);
        }

        static final class VH extends RecyclerView.ViewHolder {
            final ImageView thumb;
            final ImageView playIcon;
            final TextView liveBadge;
            final TextView indexBadge;
            final TextView caption;
            final TextView noteTitle;
            final TextView checkBadge;
            final View selectBorder;
            final TextView btnView;

            VH(@NonNull View itemView, OnItemAction listener) {
                super(itemView);
                thumb = itemView.findViewById(R.id.thumb);
                playIcon = itemView.findViewById(R.id.playIcon);
                liveBadge = itemView.findViewById(R.id.liveBadge);
                indexBadge = itemView.findViewById(R.id.indexBadge);
                caption = itemView.findViewById(R.id.caption);
                noteTitle = itemView.findViewById(R.id.noteTitle);
                checkBadge = itemView.findViewById(R.id.checkBadge);
                selectBorder = itemView.findViewById(R.id.selectBorder);
                btnView = itemView.findViewById(R.id.btnView);
                itemView.setOnClickListener(v -> {
                    int position = getBindingAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onToggle(position);
                    }
                });
                btnView.setOnClickListener(v -> {
                    int position = getBindingAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onView(position);
                    }
                });
                itemView.setOnLongClickListener(v -> {
                    int position = getBindingAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onCopyLink(position);
                        return true;
                    }
                    return false;
                });
            }
        }
    }
}
