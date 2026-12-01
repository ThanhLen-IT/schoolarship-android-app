package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class PersonalProfileActivity extends AppCompatActivity {



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_personal_profile);

        View rootView = findViewById(R.id.main);
        if (rootView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
                Insets systemBars = insets.getInsets(
                        WindowInsetsCompat.Type.systemBars()
                );

                v.setPadding(
                        systemBars.left,
                        systemBars.top,
                        systemBars.right,
                        systemBars.bottom
                );

                return insets;
            });
        }

        // Back button
        ImageButton btnBack = findViewById(R.id.btn_profile_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // Settings button -> AccountSettingsActivity
        ImageButton btnSettings = findViewById(R.id.btn_profile_settings);
        if (btnSettings != null) {
            btnSettings.setOnClickListener(v -> {
                Intent intent = new Intent(PersonalProfileActivity.this, AccountSettingsActivity.class);
                startActivity(intent);
            });
        }

        Button editUsername = findViewById(R.id.btn_follow_user);
        editUsername.setText("Chỉnh sửa username");
        editUsername.setOnClickListener(v -> editUsername());
        Button searchPeople = findViewById(R.id.btn_message_user);
        searchPeople.setText("Tìm người dùng");
        searchPeople.setOnClickListener(v -> startActivity(new Intent(this, UserDirectoryActivity.class)));

        // Register Mentee Button -> MenteeRegistrationActivity
        Button btnRegisterMentee = findViewById(R.id.btn_register_mentee);
        if (btnRegisterMentee != null) {
            btnRegisterMentee.setOnClickListener(v -> {
                Intent intent = new Intent(PersonalProfileActivity.this, MenteeRegistrationActivity.class);
                startActivity(intent);
            });
        }

        // Load saved profile data if available
        loadSavedProfileData();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!ApiUi.requireLogin(this)) return;
        ApiUi.request(this, ApiClient.getApiService().getCurrentUser(ApiUi.bearer(this)), r -> {
            if (r.getData() != null) { ProfileStore.save(this, r.getData()); loadSavedProfileData(); }
        }, m -> ApiUi.error(this, m));
    }

    private void editUsername() {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        input.setHint("@len123");
        input.setText(UsernameText.display(ProfileStore.prefs(this).getString("username", "")));
        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Chỉnh sửa username")
                .setMessage("3–30 chữ cái không dấu, số hoặc gạch dưới. Dùng để đăng nhập, tìm kiếm và nhắc tên.")
                .setView(input).setNegativeButton("Hủy", null).setPositiveButton("Lưu", null).create();
        dialog.setOnShowListener(x -> dialog.getButton(-1).setOnClickListener(v -> {
            if (!UsernameText.valid(input.getText().toString())) {
                input.setError("Username cần 3–30 chữ cái không dấu, số hoặc gạch dưới."); return;
            }
            java.util.Map<String, Object> body = new java.util.HashMap<>();
            body.put("username", UsernameText.normalize(input.getText().toString()));
            dialog.getButton(-1).setEnabled(false);
            ApiUi.request(this, ApiClient.getApiService().updateProfile(ApiUi.bearer(this), body), r -> {
                if (r.getData() != null) ProfileStore.save(this, r.getData());
                loadSavedProfileData(); dialog.dismiss();
            }, m -> { dialog.getButton(-1).setEnabled(true); input.setError(m); });
        }));
        dialog.show();
    }

    private void loadSavedProfileData() {
        SharedPreferences prefs = ProfileStore.prefs(this);
        String name = ProfileStore.name(this);
        String school = prefs.getString("university", "Chưa cập nhật trường học");
        String major = prefs.getString("major", "Chưa cập nhật ngành học");
        String bio = prefs.getString("bio", "Chưa có giới thiệu");
        String avatar = prefs.getString("avatar", "");

        TextView tvName = findViewById(R.id.tv_profile_name);
        TextView tvBio = findViewById(R.id.tv_profile_bio);
        TextView tvSchool = findViewById(R.id.tv_education_school);
        TextView tvMajor = findViewById(R.id.tv_education_major);
        ImageView ivAvatar = findViewById(R.id.iv_profile_avatar);

        if (tvName != null && !TextUtils.isEmpty(name)) {
            tvName.setText(name);
        }
        if (tvBio != null && !TextUtils.isEmpty(bio)) {
            tvBio.setText(bio);
        }
        if (tvSchool != null && !TextUtils.isEmpty(school)) {
            tvSchool.setText(school);
        }
        if (tvMajor != null && !TextUtils.isEmpty(major)) {
            tvMajor.setText(major);
        }
        if (ivAvatar != null && !TextUtils.isEmpty(avatar)) {
            RemoteImage.show(ivAvatar, avatar);
        }
    }
}
