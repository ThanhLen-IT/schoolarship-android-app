package com.example.myapplication;

import android.content.Intent;
import android.os.*;

import java.util.*;

public class NotificationsActivity extends androidx.appcompat.app.AppCompatActivity {
    private OriginalListScreen ui;
    private int page, pages;
    private boolean loading, refreshPending;
    private final RealtimeClient.Listener realtime =
            (event, data) -> {
                if ("new_notification".equals(event) || "connected".equals(event)) {
                    if (loading) refreshPending = true;
                    else load(1);
                }
            };
    private final List<MobileData.Notice> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui =
                new OriginalListScreen(
                        this,
                        R.layout.activity_notifications,
                        R.id.recycler_notifications,
                        R.id.btn_back_notifications);
        findViewById(R.id.btn_mark_all_read)
                .setOnClickListener(
                        v ->
                                ApiUi.request(
                                        this,
                                        ApiClient.getApiService().readNotices(ApiUi.bearer(this)),
                                        r -> load(1),
                                        m -> ApiUi.error(this, m)));
        registerForContextMenu(findViewById(R.id.btn_mark_all_read));
    }

    @Override
    public void onCreateContextMenu(
            android.view.ContextMenu menu,
            android.view.View view,
            android.view.ContextMenu.ContextMenuInfo info) {
        menu.add("Nhận thông báo khi chạy nền")
                .setOnMenuItemClickListener(
                        item -> {
                            startActivity(new Intent(this, BackgroundNotificationsActivity.class));
                            return true;
                        });
        menu.add("Làm mới")
                .setOnMenuItemClickListener(
                        item -> {
                            load(1);
                            return true;
                        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        RealtimeClient.get().add(realtime);
    }

    @Override
    protected void onStop() {
        RealtimeClient.get().remove(realtime);
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ApiUi.requireLogin(this)) load(1);
    }

    private void load(int n) {
        if (loading) return;
        loading = true;
        ui.loading();
        ApiUi.request(
                this,
                ApiClient.getApiService().notifications(ApiUi.bearer(this), n, 20),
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
        List<OriginalListScreen.Row> rows = new ArrayList<>();
        for (MobileData.Notice n : items)
            rows.add(
                    new OriginalListScreen.Row(
                            R.layout.item_notification_card,
                            row -> {
                                OriginalListScreen.text(
                                        row,
                                        R.id.tv_notif_title,
                                        n.title
                                                + (n.content == null || n.content.isEmpty()
                                                        ? ""
                                                        : "\n" + n.content));
                                OriginalListScreen.text(
                                        row,
                                        R.id.tv_notif_timestamp,
                                        OriginalUi.date(n.created_at, "dd/MM/yyyy HH:mm"));
                                row.findViewById(R.id.view_unread_dot)
                                        .setVisibility(
                                                n.is_read
                                                        ? android.view.View.GONE
                                                        : android.view.View.VISIBLE);
                                row.setOnClickListener(v -> open(n));
                            }));
        ui.rows(rows);
        ui.more(page < pages, "Tải thêm", () -> load(page + 1));
        ui.ready(items.isEmpty());
    }

    private void open(MobileData.Notice n) {
        ApiUi.request(
                this,
                ApiClient.getApiService().readNotice(ApiUi.bearer(this), n.id),
                r -> {
                    n.is_read = true;
                    render();
                    if ("chat".equals(n.type))
                        startActivity(
                                new Intent(this, ChatDetailActivity.class)
                                        .putExtra("conversation_id", n.reference_id));
                    else if ("community".equals(n.type))
                        startActivity(new Intent(this, MyPostsActivity.class));
                    else if ("post_mention".equals(n.type))
                        startActivity(
                                new Intent(this, PostDetailActivity.class)
                                        .putExtra("post_id", n.reference_id));
                    else if ("verification".equals(n.type))
                        startActivity(
                                new Intent(this, VerificationStatusActivity.class)
                                        .putExtra("scholarship_id", n.reference_id));
                    else if ("support".equals(n.type))
                        startActivity(new Intent(this, SupportActivity.class));
                    else if ("mentoring".equals(n.type))
                        startActivity(new Intent(this, MyApplicationsActivity.class).putExtra("application_id", n.reference_id));
                },
                m -> ApiUi.error(this, m));
    }
}
