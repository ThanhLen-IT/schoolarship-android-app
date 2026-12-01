package com.example.myapplication;

import android.os.Bundle;

public class PublicProfileActivity extends androidx.appcompat.app.AppCompatActivity {
    private MobileScreen ui;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new MobileScreen(this, "Hồ sơ người dùng");
        if (ApiUi.requireLogin(this)) load();
    }
    private void load() {
        String id = getIntent().getStringExtra("user_id");
        if (id == null) { finish(); return; }
        ui.loading();
        ApiUi.request(this, ApiClient.getApiService().publicUser(ApiUi.bearer(this), id), r -> {
            UserProfile user = r.getData();
            ui.rows.removeAllViews();
            if (user == null) { ui.ready(true); return; }
            android.widget.LinearLayout row = ui.card();
            android.widget.ImageView avatar = new android.widget.ImageView(this);
            row.addView(avatar, new android.widget.LinearLayout.LayoutParams(128,128));
            RemoteImage.show(avatar, user.getAvatarUrl());
            ui.text(row, UsernameText.name(user.getFullName(), user.getUsername()), 22);
            ui.text(row, user.getUniversity(), 16);
            ui.text(row, user.getMajor(), 16);
            ui.text(row, user.getBio(), 14);
            if (user.getSkills() != null) ui.text(row, TextJoiner.join(", ", user.getSkills()), 14);
            ui.button(row, "Nhắn tin", () -> MobileForms.chat(this, user.getId()));
            ui.ready(false);
        }, m -> ui.failed(m, this::load));
    }
}
