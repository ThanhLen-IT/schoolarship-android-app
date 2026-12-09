package com.example.myapplication;

import android.os.Bundle;

import java.util.*;

public class SupportActivity extends androidx.appcompat.app.AppCompatActivity {
    private OriginalListScreen ui;
    private boolean loading;
    private int page, pages;
    private final List<MobileData.Ticket> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui =
                new OriginalListScreen(
                        this,
                        R.layout.activity_notifications,
                        R.id.recycler_notifications,
                        R.id.btn_back_notifications);
        android.widget.Button create = findViewById(R.id.btn_mark_all_read);
        create.setText("Gửi yêu cầu mới");
        create.setOnClickListener(v -> compose());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ApiUi.requireLogin(this)) load(1);
    }

    private void compose() {
        MobileForms.input(
                this,
                "Tiêu đề yêu cầu",
                "Mô tả ngắn gọn vấn đề",
                false,
                subject ->
                        MobileForms.input(
                                this,
                                "Nội dung yêu cầu",
                                "Mô tả chi tiết để chúng tôi hỗ trợ bạn",
                                false,
                                message -> {
                                    Map<String, String> body = MobileForms.body("subject", subject);
                                    body.put("message", message);
                                    ApiUi.request(
                                            this,
                                            ApiClient.getApiService()
                                                    .support(ApiUi.bearer(this), body),
                                            r -> {
                                                ApiUi.error(this, "Đã tiếp nhận yêu cầu hỗ trợ.");
                                                load(1);
                                            },
                                            m -> ApiUi.error(this, m));
                                }));
    }

    private void load(int n) {
        if (loading) return;
        loading = true;
        ui.loading();
        ApiUi.request(
                this,
                ApiClient.getApiService().supportHistory(ApiUi.bearer(this), n, 20),
                r -> {
                    loading = false;
                    page = n;
                    pages = r.getTotalPages() == null ? n : r.getTotalPages();
                    if (n == 1) items.clear();
                    if (r.getData() != null) items.addAll(r.getData());
                    List<OriginalListScreen.Row> rows = new ArrayList<>();
                    for (MobileData.Ticket t : items)
                        rows.add(
                                new OriginalListScreen.Row(
                                        R.layout.item_notification_card,
                                        row -> {
                                            OriginalListScreen.text(
                                                    row, R.id.tv_notif_title, t.subject);
                                            OriginalListScreen.text(
                                                    row,
                                                    R.id.tv_notif_timestamp,
                                                    "open".equals(t.status)
                                                            ? "Đang chờ hỗ trợ"
                                                            : t.status);
                                            row.findViewById(R.id.view_unread_dot)
                                                    .setVisibility(android.view.View.GONE);
                                            row.setOnClickListener(
                                                    v ->
                                                            new androidx.appcompat.app.AlertDialog
                                                                            .Builder(this)
                                                                    .setTitle(t.subject)
                                                                    .setMessage(
                                                                            t.message
                                                                                    + (t.admin_response
                                                                                                    == null
                                                                                            ? ""
                                                                                            : "\n\n"
                                                                                                  + "Phản hồi:"
                                                                                                  + " "
                                                                                                    + t.admin_response))
                                                                    .setPositiveButton("Đóng", null)
                                                                    .show());
                                        }));
                    ui.rows(rows);
                    ui.more(page < pages, "Tải thêm", () -> load(page + 1));
                    ui.ready(items.isEmpty());
                },
                m -> {
                    loading = false;
                    ui.failed(m, () -> load(n));
                });
    }
}
