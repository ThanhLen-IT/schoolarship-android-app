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
                    android.widget.Button follow = findViewById(R.id.btn_follow_user);
                    boolean self = user.getId().equals(ProfileStore.prefs(this).getString("id", ""));
                    follow.setVisibility(self ? android.view.View.GONE : android.view.View.VISIBLE);
                    follow.setEnabled(true);
                    follow.setText(user.isFollowing() ? "Bỏ theo dõi" : "Theo dõi");
                    follow.setOnClickListener(v -> {
                        follow.setEnabled(false);
                        ApiUi.request(this, user.isFollowing()
                            ? ApiClient.getApiService().unfollowUser(ApiUi.bearer(this), user.getId())
                            : ApiClient.getApiService().followUser(ApiUi.bearer(this), user.getId()),
                            response -> load(), messageText -> { follow.setEnabled(true); ApiUi.error(this, messageText); });
                    });
                    ((android.widget.TextView) findViewById(R.id.tv_profile_followers)).setText(user.getFollowerCount() + " người theo dõi");
                    ((android.widget.TextView) findViewById(R.id.tv_profile_following)).setText("Đang theo dõi " + user.getFollowingCount());
                    ((android.widget.TextView) findViewById(R.id.tv_profile_posts)).setText(user.getPostCount() + " bài viết");
                    android.widget.Button message = findViewById(R.id.btn_message_user);
                    message.setText("Nhắn tin");
                    message.setOnClickListener(v -> MobileForms.chat(this, user.getId()));
                },
                m -> ApiUi.error(this, m));
    }
}
