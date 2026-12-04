package com.example.myapplication;

import android.os.Bundle;

import java.util.*;

public class MyPostsActivity extends androidx.appcompat.app.AppCompatActivity {
    private OriginalListScreen ui;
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
        ui =
                new OriginalListScreen(
                        this, R.layout.activity_community, R.id.recycler_community_feed, 0);
        findViewById(R.id.btn_write_post)
                .setOnClickListener(
                        v ->
                                startActivity(
                                        new android.content.Intent(
                                                this, CreatePostActivity.class)));
        ((android.widget.EditText) findViewById(R.id.et_community_search))
                .setHint("Tìm bài viết của tôi");
        ((android.widget.EditText) findViewById(R.id.et_community_search))
                .addTextChangedListener(
                        new android.text.TextWatcher() {
                            public void beforeTextChanged(
                                    CharSequence s, int start, int count, int after) {}

                            public void onTextChanged(
                                    CharSequence s, int start, int before, int count) {
                                render();
                            }

                            public void afterTextChanged(android.text.Editable s) {}
                        });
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
        List<OriginalListScreen.Row> rows = new ArrayList<>();
        CommunityPostAdapter cards = new CommunityPostAdapter(items, () -> load(1));
        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            CommunityPost p = items.get(i);
            String term =
                    ((android.widget.EditText) findViewById(R.id.et_community_search))
                            .getText()
                            .toString()
                            .toLowerCase(java.util.Locale.ROOT);
            if (!((p.getTitle() == null ? "" : p.getTitle())
                            + " "
                            + (p.getRawContent() == null ? "" : p.getRawContent()))
                    .toLowerCase(java.util.Locale.ROOT)
                    .contains(term)) continue;
            rows.add(
                    new OriginalListScreen.Row(
                            R.layout.item_community_post,
                            row -> {
                                cards.onBindViewHolder(
                                        new CommunityPostAdapter.ViewHolder(row), index);
                                String status =
                                        "published".equals(p.getModerationStatus())
                                                ? "Đã công khai"
                                                : "hidden".equals(p.getModerationStatus())
                                                        ? "Đã ẩn / từ chối"
                                                        : "Chờ duyệt";
                                OriginalListScreen.text(
                                        row,
                                        R.id.tv_post_time,
                                        status
                                                + (p.getModerationReason() == null
                                                        ? ""
                                                        : "\nLý do: " + p.getModerationReason()));
                                if (!"published".equals(p.getModerationStatus())) {
                                    row.findViewById(R.id.btn_bookmark).setVisibility(android.view.View.GONE);
                                    row.findViewById(R.id.btn_like)
                                            .setVisibility(android.view.View.GONE);
                                    row.findViewById(R.id.btn_comment)
                                            .setVisibility(android.view.View.GONE);
                                }
                            }));
        }
        ui.rows(rows);
        ui.more(page < pages, "Tải thêm", () -> load(page + 1));
        ui.ready(rows.isEmpty());
    }
}
