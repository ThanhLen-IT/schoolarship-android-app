package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

public class MentorDetailActivity extends androidx.appcompat.app.AppCompatActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String mentor = getIntent().getStringExtra("mentor_id"),
                scholarship = getIntent().getStringExtra("scholarship_id");
        if (mentor == null || scholarship == null || mentor.isEmpty() || scholarship.isEmpty()) {
            finish();
            return;
        }
        OriginalUi.mount(this, R.layout.activity_personal_profile, R.id.btn_profile_back);
        findViewById(R.id.btn_profile_settings).setVisibility(View.GONE);
        findViewById(R.id.btn_follow_user).setVisibility(View.GONE);
        Button apply = findViewById(R.id.btn_register_mentee);
        apply.setEnabled(false);
        apply.setText("Đăng ký làm Mentee");
        Button chat = findViewById(R.id.btn_message_user);
        chat.setText("Nhắn tin");
        chat.setOnClickListener(v -> MobileForms.chat(this, mentor));
        ApiUi.request(
                this,
                ApiClient.getApiService().mentor(mentor, scholarship),
                r -> {
                    if (r.getData() == null || r.getData().mentor == null) {
                        ApiUi.error(this, "Không có thông tin Mentor.");
                        return;
                    }
                    UserProfile user = r.getData().mentor;
                    OriginalUi.profile(this, user);
                    apply.setEnabled(user.canApplyForMentoring());
                    if (!user.canApplyForMentoring()) apply.setText("Học bổng đã hết hạn");
                    apply.setOnClickListener(
                            v ->
                                    startActivity(
                                            new Intent(this, MenteeRegistrationActivity.class)
                                                    .putExtra("mentor_id", mentor)
                                                    .putExtra("scholarship_id", scholarship)
                                                    .putExtra(
                                                            "scholarship_title",
                                                            getIntent()
                                                                    .getStringExtra(
                                                                            "scholarship_title"))));
                },
                m -> ApiUi.error(this, m));
    }
}
