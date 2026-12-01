package com.example.myapplication;

import android.os.Bundle;

public class PostDetailActivity extends androidx.appcompat.app.AppCompatActivity {
    private MobileScreen ui;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); ui = new MobileScreen(this, "Bài viết"); load();
    }
    private void load() {
        String id = getIntent().getStringExtra("post_id");
        if (id == null) { finish(); return; }
        ui.loading();
        ApiUi.request(this, ApiClient.getApiService().getPost(id), r -> {
            ui.rows.removeAllViews();
            CommunityPost post = r.getData();
            if (post == null) { ui.ready(true); return; }
            android.widget.LinearLayout row = ui.card();
            ui.text(row, post.getAuthorName(), 18);
            MentionText.bind(ui.text(row, "", 16), post);
            ui.ready(false);
        }, m -> ui.failed(m, this::load));
    }
}
