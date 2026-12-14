package com.xhs.downloader;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/** 设备上验证预览页/查看页布局可正常加载（不依赖小红书登录）。 */
@RunWith(AndroidJUnit4.class)
public class PreviewSmokeTest {

    private String readAsset(Context context, String name) throws Exception {
        try (InputStream in = context.getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private void loadAlbum() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getContext();
        String json = readAsset(context, "album.json");
        Note note = NoteParser.parse(new JSONObject(json), "");
        Session.set(Collections.singletonList(new Session.Entry(note, json, "")));
    }

    @Test
    public void previewGridShowsAlbumItems() throws Exception {
        loadAlbum();
        try (ActivityScenario<PreviewActivity> scenario =
                     ActivityScenario.launch(PreviewActivity.class)) {
            scenario.onActivity(activity -> {
                RecyclerView grid = activity.findViewById(R.id.grid);
                assertNotNull(grid.getAdapter());
                assertEquals(3, grid.getAdapter().getItemCount());

                TextView selection = activity.findViewById(R.id.selectionText);
                assertEquals("已选择 3 / 3", selection.getText().toString());
                TextView selectAll = activity.findViewById(R.id.btnSelectAll);
                assertEquals("取消全选", selectAll.getText().toString());
                TextView save = activity.findViewById(R.id.btnSave);
                assertEquals(View.VISIBLE, save.getVisibility());
                assertEquals("保存选中 (3)", save.getText().toString());

                RecyclerView.ViewHolder holder = grid.findViewHolderForAdapterPosition(0);
                assertNotNull(holder);
                holder.itemView.performClick();
                assertEquals("已选择 2 / 3", selection.getText().toString());
                assertEquals("保存选中 (2)", save.getText().toString());
                assertEquals(View.VISIBLE,
                        holder.itemView.findViewById(R.id.checkBadge).getVisibility());

                selectAll.performClick();
                assertEquals("已选择 3 / 3", selection.getText().toString());
            });
        }
    }

    @Test
    public void viewerToggleSyncsBackToPreview() throws Exception {
        loadAlbum();
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, ViewerActivity.class);
        intent.putExtra(PreviewActivity.EXTRA_INDEX, 0);
        try (ActivityScenario<ViewerActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                TextView select = activity.findViewById(R.id.btnSelect);
                assertEquals("已选 ✓", select.getText().toString());
                select.performClick();
                assertEquals("选择", select.getText().toString());
            });
        }

        try (ActivityScenario<PreviewActivity> scenario =
                     ActivityScenario.launch(PreviewActivity.class)) {
            scenario.onActivity(activity -> {
                TextView selection = activity.findViewById(R.id.selectionText);
                assertEquals("已选择 2 / 3", selection.getText().toString());
            });
        }
    }

    @Test
    public void viewerActivityInflatesForAlbumImage() throws Exception {
        loadAlbum();
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, ViewerActivity.class);
        intent.putExtra(PreviewActivity.EXTRA_INDEX, 0);
        try (ActivityScenario<ViewerActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                View zoom = activity.findViewById(R.id.zoomImage);
                assertNotNull(zoom);
                assertEquals(View.VISIBLE, zoom.getVisibility());
            });
        }
    }
}
