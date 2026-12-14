package com.xhs.downloader;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 读取用户主页的笔记列表（支持滚到底部自动加载更多），勾选后逐条解析。 */
public class ProfileActivity extends AppCompatActivity {

    static final String EXTRA_PROFILE_URL = "profile_url";
    static final String EXTRA_XSEC_SOURCE = "xsec_source";

    private static final long PROFILE_TIMEOUT_MS = 60000;
    private static final long NOTE_TIMEOUT_MS = 60000;
    private static final long MORE_TIMEOUT_MS = 15000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ActivityResultLauncher<Intent> loginLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadProfile();
                }
            });

    private String profileUrl = "";
    private String xsecSource = "pc_user";
    private WebLoader webLoader;

    private final List<ProfilePage.Note> notes = new ArrayList<>();
    private final List<ProfilePage.Note> parseQueue = new ArrayList<>();
    private final List<Session.Entry> parsedEntries = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();

    private ProfileAdapter adapter;
    private RecyclerView grid;
    private TextView statusText;
    private TextView hintText;
    private TextView emptyText;
    private TextView busyText;
    private View busyOverlay;
    private MaterialButton btnSelectAll;
    private MaterialButton btnParseSelected;
    private boolean busy;
    private boolean loadingMore;
    private boolean noMore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        profileUrl = getIntent().getStringExtra(EXTRA_PROFILE_URL);
        String source = getIntent().getStringExtra(EXTRA_XSEC_SOURCE);
        if (source != null && !source.isEmpty()) {
            xsecSource = source;
        }
        if (profileUrl == null || profileUrl.isEmpty()) {
            Toast.makeText(this, "缺少用户主页地址", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        statusText = findViewById(R.id.statusText);
        hintText = findViewById(R.id.hintText);
        emptyText = findViewById(R.id.emptyText);
        busyText = findViewById(R.id.busyText);
        busyOverlay = findViewById(R.id.busyOverlay);
        btnSelectAll = findViewById(R.id.btnSelectAll);
        btnParseSelected = findViewById(R.id.btnParseSelected);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSelectAll.setOnClickListener(v -> toggleSelectAll());
        btnParseSelected.setOnClickListener(v -> startParseSelected());
        hintText.setOnClickListener(v -> {
            if (!busy && !loadingMore && !noMore && !notes.isEmpty()) {
                loadMore();
            }
        });

        grid = findViewById(R.id.grid);
        grid.setLayoutManager(new GridLayoutManager(this, 3));
        adapter = new ProfileAdapter(notes, position -> toggleNote(position));
        grid.setAdapter(adapter);
        grid.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0) {
                    maybeLoadMore();
                }
            }
        });

        webLoader = new WebLoader(this, findViewById(R.id.webContainer));
        loadProfile();
    }

    private void loadProfile() {
        if (!Network.isOnline(this)) {
            setBusy(false, "");
            statusText.setText("当前无网络连接");
            emptyText.setText("当前无网络连接，请检查网络后重试。");
            emptyText.setVisibility(View.VISIBLE);
            showLoadFailure("网络不可用", "当前无网络连接，请检查网络后重试。");
            return;
        }
        setBusy(true, "正在读取用户主页…");
        statusText.setText("正在读取用户主页…");
        emptyText.setVisibility(View.GONE);
        loadingMore = false;
        noMore = false;
        webLoader.loadProfile(profileUrl, PROFILE_TIMEOUT_MS, new WebLoader.ProfileCallback() {
            @Override
            public void onProfile(String json, String pageUrl) {
                io.execute(() -> {
                    List<ProfilePage.Note> loaded = new ArrayList<>();
                    String error = "";
                    try {
                        loaded = ProfilePage.parse(json);
                    } catch (Exception e) {
                        error = Errors.friendly(e);
                    }
                    final List<ProfilePage.Note> result = loaded;
                    final String failure = error;
                    main.post(() -> onProfileLoaded(result, failure));
                });
            }

            @Override
            public void onFail(String message) {
                setBusy(false, "");
                statusText.setText("主页读取失败");
                emptyText.setText(message);
                emptyText.setVisibility(View.VISIBLE);
                showLoadFailure("未能读取用户笔记", message);
            }
        });
    }

    private void onProfileLoaded(List<ProfilePage.Note> loaded, String error) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        setBusy(false, "");
        loadingMore = false;
        noMore = false;
        notes.clear();
        notes.addAll(loaded);
        adapter.notifyDataSetChanged();
        if (!error.isEmpty()) {
            statusText.setText("笔记列表解析失败");
            emptyText.setText("笔记列表解析失败：" + error);
            emptyText.setVisibility(View.VISIBLE);
            return;
        }
        if (notes.isEmpty()) {
            statusText.setText("没有读到笔记");
            emptyText.setText("没有读取到公开笔记。\n可能该用户没有公开笔记，或主页需要登录后查看。\n"
                    + "可以先点「扫码登录」再重试。");
            emptyText.setVisibility(View.VISIBLE);
            return;
        }
        emptyText.setVisibility(View.GONE);
        statusText.setText("共 " + notes.size() + " 条笔记");
        hintText.setText("共 " + notes.size()
                + " 条笔记。继续上滑会自动加载更多，勾选后点「解析选中」。");
        updateSelection();
        grid.postDelayed(this::maybeLoadMore, 600);
    }

    /** 列表接近底部时自动请求下一页。 */
    private void maybeLoadMore() {
        if (busy || loadingMore || noMore || notes.isEmpty() || adapter == null) {
            return;
        }
        GridLayoutManager manager = (GridLayoutManager) grid.getLayoutManager();
        if (manager == null) {
            return;
        }
        int last = manager.findLastVisibleItemPosition();
        if (last >= adapter.getItemCount() - 4) {
            loadMore();
        }
    }

    private void loadMore() {
        if (busy || loadingMore || noMore) {
            return;
        }
        if (!Network.isOnline(this)) {
            hintText.setText("当前无网络连接，点此重试");
            return;
        }
        loadingMore = true;
        hintText.setText("共 " + notes.size() + " 条笔记 · 正在加载更多…");
        final int before = notes.size();
        webLoader.loadMoreProfile(before, MORE_TIMEOUT_MS, new WebLoader.MoreCallback() {
            @Override
            public void onMore(String json) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                io.execute(() -> {
                    List<ProfilePage.Note> extra = null;
                    String error = "";
                    try {
                        extra = ProfilePage.parse(json);
                    } catch (Exception e) {
                        error = Errors.friendly(e);
                    }
                    final List<ProfilePage.Note> parsed = extra;
                    final String failure = error;
                    main.post(() -> onMoreLoaded(parsed, failure));
                });
            }

            @Override
            public void onNoMore() {
                main.post(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    loadingMore = false;
                    noMore = true;
                    statusText.setText("已加载全部 " + notes.size() + " 条笔记");
                    hintText.setText("已加载全部 " + notes.size()
                            + " 条笔记。勾选后点「解析选中」。");
                });
            }

            @Override
            public void onFail(String message) {
                main.post(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    loadingMore = false;
                    hintText.setText("加载更多失败：" + firstLine(message) + "（点此重试）");
                });
            }
        });
    }

    private void onMoreLoaded(List<ProfilePage.Note> parsed, String error) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        loadingMore = false;
        if (parsed == null) {
            hintText.setText("加载更多失败：" + error + "（点此重试）");
            return;
        }
        int added = ProfilePage.appendNew(notes, parsed);
        if (added == 0) {
            noMore = true;
            statusText.setText("已加载全部 " + notes.size() + " 条笔记");
            hintText.setText("已加载全部 " + notes.size()
                    + " 条笔记。勾选后点「解析选中」。");
            return;
        }
        adapter.notifyDataSetChanged();
        statusText.setText("共 " + notes.size() + " 条笔记");
        hintText.setText("共 " + notes.size()
                + " 条笔记。继续上滑会自动加载更多，勾选后点「解析选中」。");
        updateSelection();
        // 如果用户仍停留在底部，继续自动加载下一页。
        grid.postDelayed(this::maybeLoadMore, 400);
    }

    private void toggleNote(int position) {
        if (position < 0 || position >= notes.size()) {
            return;
        }
        ProfilePage.Note note = notes.get(position);
        note.checked = !note.checked;
        adapter.notifyItemChanged(position);
        updateSelection();
    }

    private void toggleSelectAll() {
        boolean allChecked = !notes.isEmpty();
        for (ProfilePage.Note note : notes) {
            if (!note.checked) {
                allChecked = false;
                break;
            }
        }
        for (ProfilePage.Note note : notes) {
            note.checked = !allChecked;
        }
        adapter.notifyDataSetChanged();
        updateSelection();
    }

    private void updateSelection() {
        int count = 0;
        for (ProfilePage.Note note : notes) {
            if (note.checked) {
                count++;
            }
        }
        boolean allChecked = !notes.isEmpty() && count == notes.size();
        btnSelectAll.setText(allChecked ? "取消全选" : "全选");
        btnParseSelected.setText("解析选中 (" + count + ")");
        btnParseSelected.setEnabled(count > 0 && !busy);
    }

    private void startParseSelected() {
        if (busy) {
            return;
        }
        parseQueue.clear();
        for (ProfilePage.Note note : notes) {
            if (note.checked) {
                parseQueue.add(note);
            }
        }
        if (parseQueue.isEmpty()) {
            Toast.makeText(this, "请先勾选要解析的笔记", Toast.LENGTH_SHORT).show();
            return;
        }
        loadingMore = false;
        parsedEntries.clear();
        failures.clear();
        setBusy(true, "正在解析笔记…");
        parseNext(0);
    }

    private void parseNext(int position) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (position >= parseQueue.size()) {
            finishParse();
            return;
        }
        ProfilePage.Note note = parseQueue.get(position);
        String title = note.displayTitle();
        statusText.setText("正在解析 " + (position + 1) + "/" + parseQueue.size());
        busyText.setText("正在解析 " + (position + 1) + "/" + parseQueue.size()
                + "\n" + title);
        final String url = noteUrl(note);
        webLoader.loadNote(url, note.id, NOTE_TIMEOUT_MS, new WebLoader.NoteCallback() {
            @Override
            public void onNote(String json, String pageUrl) {
                io.execute(() -> {
                    try {
                        org.json.JSONObject object = new org.json.JSONObject(json);
                        Note parsed = NoteParser.parse(object, url);
                        if (parsed.noteId.isEmpty()) {
                            parsed.noteId = note.id;
                        }
                        Session.Entry entry = new Session.Entry(parsed, object.toString(2), url);
                        main.post(() -> {
                            parsedEntries.add(entry);
                            parseNext(position + 1);
                        });
                    } catch (Exception e) {
                        main.post(() -> {
                            failures.add(title + "：" + Errors.friendly(e));
                            parseNext(position + 1);
                        });
                    }
                });
            }

            @Override
            public void onFail(String message) {
                failures.add(title + "：" + firstLine(message));
                main.post(() -> parseNext(position + 1));
            }
        });
    }

    private void finishParse() {
        setBusy(false, "");
        if (parsedEntries.isEmpty()) {
            statusText.setText("解析失败");
            new AlertDialog.Builder(this)
                    .setTitle("没有解析成功")
                    .setMessage(failures.isEmpty()
                            ? "所有笔记都没有读取到数据，请确认登录状态后重试。"
                            : joinFailures())
                    .setPositiveButton("重试", (dialog, which) -> startParseSelected())
                    .setNegativeButton("关闭", null)
                    .show();
            return;
        }
        Session.set(parsedEntries);
        statusText.setText("已解析 " + parsedEntries.size() + "/" + parseQueue.size()
                + " 条，正在打开预览…");
        if (!failures.isEmpty()) {
            Toast.makeText(this, failures.size() + " 条笔记解析失败", Toast.LENGTH_LONG).show();
        }
        startActivity(new Intent(this, PreviewActivity.class));
    }

    private String joinFailures() {
        StringBuilder builder = new StringBuilder();
        int limit = Math.min(failures.size(), 6);
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                builder.append('\n');
            }
            builder.append("· ").append(failures.get(i));
        }
        if (failures.size() > limit) {
            builder.append("\n…共 ").append(failures.size()).append(" 条");
        }
        return builder.toString();
    }

    private String noteUrl(ProfilePage.Note note) {
        StringBuilder builder = new StringBuilder("https://www.xiaohongshu.com/explore/")
                .append(note.id);
        if (!note.xsecToken.isEmpty()) {
            builder.append("?xsec_token=").append(Uri.encode(note.xsecToken));
            builder.append("&xsec_source=")
                    .append(Uri.encode(xsecSource.isEmpty() ? "pc_user" : xsecSource));
        }
        return builder.toString();
    }

    private void setBusy(boolean value, String text) {
        busy = value;
        busyOverlay.setVisibility(value ? View.VISIBLE : View.GONE);
        busyText.setText(text);
        btnSelectAll.setEnabled(!value && !notes.isEmpty());
        if (value) {
            btnParseSelected.setEnabled(false);
        } else {
            updateSelection();
        }
    }

    private static String firstLine(String message) {
        if (message == null) {
            return "";
        }
        int index = message.indexOf('\n');
        return index < 0 ? message : message.substring(0, index);
    }

    private void showLoadFailure(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("重试", (dialog, which) -> loadProfile())
                .setNeutralButton("去登录", (dialog, which) ->
                        loginLauncher.launch(new Intent(this, LoginActivity.class)))
                .setNegativeButton("关闭", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        if (webLoader != null) {
            webLoader.destroy();
        }
        io.shutdownNow();
        super.onDestroy();
    }

    private interface OnNoteClick {
        void onClick(int position);
    }

    private static final class ProfileAdapter extends RecyclerView.Adapter<ProfileAdapter.VH> {

        private final List<ProfilePage.Note> data;
        private final OnNoteClick listener;

        ProfileAdapter(List<ProfilePage.Note> data, OnNoteClick listener) {
            this.data = data;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_profile_note, parent, false);
            return new VH(view, listener);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            ProfilePage.Note note = data.get(position);
            holder.title.setText(note.displayTitle());
            Images.load(holder.cover, note.cover);
            holder.check.setChecked(note.checked);
            int color = ContextCompat.getColor(holder.itemView.getContext(),
                    note.checked ? R.color.xhs_red : R.color.divider);
            holder.card.setStrokeColor(color);
            float density = holder.itemView.getResources().getDisplayMetrics().density;
            holder.card.setStrokeWidth(Math.round((note.checked ? 2 : 1) * density));

            String badge = typeLabel(note.type);
            holder.typeBadge.setVisibility(badge.isEmpty() ? View.GONE : View.VISIBLE);
            holder.typeBadge.setText(badge);
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        @Override
        public void onViewRecycled(@NonNull VH holder) {
            Images.clear(holder.cover);
            super.onViewRecycled(holder);
        }

        private static String typeLabel(String type) {
            switch (type == null ? "" : type) {
                case "video":
                    return "视频";
                case "normal":
                    return "";
                default:
                    return "";
            }
        }

        static final class VH extends RecyclerView.ViewHolder {
            final MaterialCardView card;
            final ImageView cover;
            final MaterialCheckBox check;
            final TextView title;
            final TextView typeBadge;

            VH(@NonNull View itemView, OnNoteClick listener) {
                super(itemView);
                card = (MaterialCardView) itemView;
                cover = itemView.findViewById(R.id.cover);
                check = itemView.findViewById(R.id.check);
                title = itemView.findViewById(R.id.title);
                typeBadge = itemView.findViewById(R.id.typeBadge);
                itemView.setOnClickListener(v -> {
                    int position = getBindingAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onClick(position);
                    }
                });
            }
        }
    }
}
