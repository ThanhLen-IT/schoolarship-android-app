package com.example.myapplication;

import android.os.Bundle;

public class PublicProfileActivity extends androidx.appcompat.app.AppCompatActivity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        OriginalUi.mount(this, R.layout.activity_personal_profile, R.id.btn_profile_back);
        findViewById(R.id.btn_profile_settings).setVisibility(android.view.View.GONE);
        findViewById(R.id.btn_follow_user).setVisibility(android.view.View.GONE);
        findViewById(R.id.btn_register_mentee).setVisibility(android.view.View.GONE);
        if (ApiUi.requireLogin(this)) load();
    }

    private void load() {
        String id = getIntent().getStringExtra("user_id");
        if (id == null) {
            finish();
            return;
        }

        ApiUi.request(
                this,
                ApiClient.getApiService().publicUser(ApiUi.bearer(this), id),
                r -> {
                    UserProfile user = r.getData();
                    if (user == null) {
                        ApiUi.error(this, "Không có hồ sơ người dùng.");
                        return;
                    }
                    OriginalUi.profile(this, user);
                    android.widget.Button message = findViewById(R.id.btn_message_user);
                    message.setText("Nhắn tin");
                    message.setOnClickListener(v -> MobileForms.chat(this, user.getId()));
                },
                m -> ApiUi.error(this, m));
    }
}
