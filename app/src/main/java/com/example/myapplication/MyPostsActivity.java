package com.example.myapplication;

import android.os.Bundle;

import java.util.*;

public class MyPostsActivity extends androidx.appcompat.app.AppCompatActivity {
    private MobileScreen ui;
    private int page, pages;
    private boolean loading, refreshPending;
    private final List<CommunityPost> items = new ArrayList<>();
    private final RealtimeClient.Listener realtime =
            (event, data) -> {
                if ("new_notification".equals(event) || "connected".equals(event)) {
                    if (loading) refreshPending = true;
                    else load(1);
                }
            };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui = new MobileScreen(this, "Bài viết của tôi");
        ui.button(ui.footer, "Làm mới", () -> load(1));
    }

    @Override
    protected void onStart() {
        super.onStart();
        RealtimeClient.get().add(realtime);
        if (ApiUi.requireLogin(this)) load(1);
    }

    @Override
    protected void onStop() {
        RealtimeClient.get().remove(realtime);
        super.onStop();
    }

    private void load(int n) {
        if (loading) return;
        loading = true;
        ui.loading();
        ApiUi.request(
                this,
                ApiClient.getApiService().myPosts(ApiUi.bearer(this), n, 20),
                r -> {
                    loading = false;
                    page = n;
                    pages = r.getTotalPages() == null ? n : r.getTotalPages();
                    if (n == 1) items.clear();
                    if (r.getData() != null) items.addAll(r.getData());
                    render();
                    if (refreshPending) {
                        refreshPending = false;
                        load(1);
                    }
                },
                m -> {
                    loading = false;
                    ui.failed(m, () -> load(n));
                });
    }

    private void render() {
        ui.rows.removeAllViews();
        for (CommunityPost p : items) {
            android.widget.LinearLayout row = ui.card();
            ui.text(row, p.getTitle(), 18);
            String status =
                    "published".equals(p.getModerationStatus())
                            ? "Đã công khai"
                            : "hidden".equals(p.getModerationStatus())
                                    ? "Đã ẩn / từ chối"
                                    : "Chờ duyệt";
            ui.text(row, status, 14);
            ui.text(row, p.getRawContent(), 14);
            if (p.getModerationReason() != null)
                ui.text(row, "Lý do: " + p.getModerationReason(), 14);
        }
        if (page < pages) ui.button(ui.rows, "Tải thêm", () -> load(page + 1));
        ui.ready(items.isEmpty());
    }
}
