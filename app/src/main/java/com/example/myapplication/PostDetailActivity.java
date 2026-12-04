package com.example.myapplication;

import android.os.Bundle;

public class PostDetailActivity extends androidx.appcompat.app.AppCompatActivity {
    private OriginalListScreen ui;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui =
                new OriginalListScreen(
                        this, R.layout.activity_community, R.id.recycler_community_feed, 0);
        findViewById(R.id.layout_top_section).setVisibility(android.view.View.GONE);
        load();
    }

    private void load() {
        String id = getIntent().getStringExtra("post_id");
        if (id == null) {
            finish();
            return;
        }
        ui.loading();
        ApiUi.request(
                this,
                ApiClient.getApiService().getPost(ApiUi.bearer(this), id),
                r -> {
                    CommunityPost post = r.getData();
                    if (post == null) {
                        ui.rows(new java.util.ArrayList<>());
                        ui.ready(true);
                        return;
                    }
                    java.util.List<OriginalListScreen.Row> rows = new java.util.ArrayList<>();
                    CommunityPostAdapter cards =
                            new CommunityPostAdapter(java.util.Collections.singletonList(post));
                    rows.add(
                            new OriginalListScreen.Row(
                                    R.layout.item_community_post,
                                    row ->
                                            cards.onBindViewHolder(
                                                    new CommunityPostAdapter.ViewHolder(row), 0)));
                    ui.rows(rows);
                    ui.ready(false);
                },
                m -> ui.failed(m, this::load));
    }
}
