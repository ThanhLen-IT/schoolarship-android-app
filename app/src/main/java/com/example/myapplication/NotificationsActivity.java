package com.example.myapplication;

import android.content.Intent;
import android.os.*;

import java.util.*;

public class NotificationsActivity extends androidx.appcompat.app.AppCompatActivity {
    private OriginalListScreen ui;
    private int page, pages, totalNotices, unreadNotices;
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
                                        r -> {
                                            if (loading) refreshPending = true;
                                            else load(1);
                                        },
                                        m -> ApiUi.error(this, m)));
        findViewById(R.id.btn_deadline_reminders).setOnClickListener(v -> reminderPreferences());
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
                    totalNotices = r.getTotal() == null ? 0 : r.getTotal();
                    unreadNotices = r.getUnreadCount() == null ? 0 : r.getUnreadCount();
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
        ((android.widget.TextView)findViewById(R.id.tv_notifications_summary)).setText(
                totalNotices + " thông báo · " + unreadNotices + " chưa đọc");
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
                                row.setBackgroundResource(n.is_read ? R.drawable.bg_input_field : R.drawable.bg_notification_unread);
                                ((android.widget.TextView)row.findViewById(R.id.tv_notif_title)).setTypeface(null,
                                        n.is_read ? android.graphics.Typeface.NORMAL : android.graphics.Typeface.BOLD);
                                android.widget.TextView readState = row.findViewById(R.id.tv_notif_read_state);
                                readState.setText(n.is_read ? "Đã đọc" : "Chưa đọc");
                                readState.setTextColor(androidx.core.content.ContextCompat.getColor(this,
                                        n.is_read ? R.color.color_text_hint : R.color.color_primary));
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

    private void reminderPreferences() {
        android.view.View button = findViewById(R.id.btn_deadline_reminders);
        button.setEnabled(false);
        ApiUi.request(this, ApiClient.getApiService().notificationPreferences(ApiUi.bearer(this)), r -> {
            button.setEnabled(true);
            if (r.getData() == null) return;
            final int[] selection = {r.getData().deadline_reminders ? 0 : 1};
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(R.string.deadline_reminders_title)
                    .setSingleChoiceItems(new String[]{getString(R.string.deadline_reminders_on), getString(R.string.deadline_reminders_off)}, selection[0],
                            (dialog, which) -> selection[0] = which)
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Lưu", (dialog, which) -> {
                        button.setEnabled(false);
                        ApiUi.request(this, ApiClient.getApiService().notificationPreferences(ApiUi.bearer(this),
                                java.util.Collections.singletonMap("deadline_reminders", selection[0] == 0)), saved -> {
                            button.setEnabled(true);
                            android.widget.Toast.makeText(this, R.string.deadline_reminders_saved, android.widget.Toast.LENGTH_SHORT).show();
                        }, error -> { button.setEnabled(true); ApiUi.error(this, error); });
                    }).show();
        }, error -> { button.setEnabled(true); ApiUi.error(this, error); });
    }

    private void open(MobileData.Notice n) {
        ApiUi.request(
                this,
                ApiClient.getApiService().readNotice(ApiUi.bearer(this), n.id),
                r -> {
                    if (!n.is_read) unreadNotices = Math.max(0, unreadNotices - 1);
                    n.is_read = true;
                    render();
                    if ("scholarship_deadline".equals(n.type))
                        startActivity(new Intent(this, ScholarshipDetailActivity.class)
                                .putExtra(ScholarshipDetailActivity.EXTRA_SCHOLARSHIP_ID, n.reference_id));
                    else if ("chat".equals(n.type))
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
