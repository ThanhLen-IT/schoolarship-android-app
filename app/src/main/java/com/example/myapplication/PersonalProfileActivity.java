package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class PersonalProfileActivity extends AppCompatActivity {

    public static final String EXTRA_IS_SELF_PROFILE = "extra_is_self_profile";

    private boolean isSelfProfile = true;
    private boolean isEditing = false;
    private boolean isFollowing = false;

    private TextView tvName, tvHeadline, tvBio, tvSchool, tvMajor, tvExpRole, tvExpOrg;
    private ImageView ivAvatar;
    private View btnEditProfile, layoutVisitorActions, layoutEditSaveActions, btnSettings;
    private Button btnEditSave, btnEditCancel;

    private String avatarPath = "";

    private final ActivityResultLauncher<String[]> pickAvatarLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null && isEditing) {
                    importAvatar(uri);
                }
            });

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

        isSelfProfile = getIntent().getBooleanExtra(EXTRA_IS_SELF_PROFILE, true);

        // Back button
        ImageButton btnBack = findViewById(R.id.btn_profile_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // Settings button -> AccountSettingsActivity
        btnSettings = findViewById(R.id.btn_profile_settings);
        if (btnSettings != null) {
            btnSettings.setOnClickListener(v -> {
                Intent intent = new Intent(PersonalProfileActivity.this, AccountSettingsActivity.class);
                startActivity(intent);
            });
        }

        // Views
        tvName = findViewById(R.id.tv_profile_name);
        tvHeadline = findViewById(R.id.tv_profile_student_status);
        tvBio = findViewById(R.id.tv_profile_bio);
        tvSchool = findViewById(R.id.tv_education_school);
        tvMajor = findViewById(R.id.tv_education_major);
        tvExpRole = findViewById(R.id.tv_experience_role);
        tvExpOrg = findViewById(R.id.tv_experience_org);
        ivAvatar = findViewById(R.id.iv_profile_avatar);

        btnEditProfile = findViewById(R.id.btn_edit_profile);
        layoutVisitorActions = findViewById(R.id.layout_visitor_actions);
        layoutEditSaveActions = findViewById(R.id.layout_edit_save_actions);
        btnEditSave = findViewById(R.id.btn_edit_save);
        btnEditCancel = findViewById(R.id.btn_edit_cancel);

        // Follow Button (Visitor Mode)
        Button btnFollow = findViewById(R.id.btn_follow_user);
        if (btnFollow != null) {
            btnFollow.setOnClickListener(v -> {
                isFollowing = !isFollowing;
                btnFollow.setText(isFollowing ? "Đang Theo dõi" : "+ Follow");
                Toast.makeText(this, isFollowing ? "Đã theo dõi Loan Nguyễn Kim" : "Bỏ theo dõi", Toast.LENGTH_SHORT).show();
            });
        }

        // Message Button (Visitor Mode) -> MessagesActivity
        Button btnMessage = findViewById(R.id.btn_message_user);
        if (btnMessage != null) {
            btnMessage.setOnClickListener(v -> {
                Intent intent = new Intent(PersonalProfileActivity.this, MessagesActivity.class);
                startActivity(intent);
            });
        }

        // Register Mentee Button (Visitor Mode) -> MenteeRegistrationActivity
        Button btnRegisterMentee = findViewById(R.id.btn_register_mentee);
        if (btnRegisterMentee != null) {
            btnRegisterMentee.setOnClickListener(v -> {
                Intent intent = new Intent(PersonalProfileActivity.this, MenteeRegistrationActivity.class);
                startActivity(intent);
            });
        }

        // Edit Profile Button (Self Mode)
        if (btnEditProfile != null) {
            btnEditProfile.setOnClickListener(v -> showEditProfileDialog());
        }

        if (btnEditSave != null) {
            btnEditSave.setOnClickListener(v -> saveProfileChanges());
        }

        if (btnEditCancel != null) {
            btnEditCancel.setOnClickListener(v -> cancelEditing());
        }

        if (ivAvatar != null) {
            ivAvatar.setOnClickListener(v -> {
                if (isSelfProfile) {
                    pickAvatarLauncher.launch(new String[]{"image/*"});
                }
            });
        }

        // Configure Mode UI
        setupModeUI();

        // Load saved profile data
        loadSavedProfileData();
    }

    private void setupModeUI() {
        if (isSelfProfile) {
            if (btnEditProfile != null) btnEditProfile.setVisibility(View.VISIBLE);
            if (layoutVisitorActions != null) layoutVisitorActions.setVisibility(View.GONE);
            if (btnSettings != null) btnSettings.setVisibility(View.VISIBLE);
        } else {
            if (btnEditProfile != null) btnEditProfile.setVisibility(View.GONE);
            if (layoutVisitorActions != null) layoutVisitorActions.setVisibility(View.VISIBLE);
            if (btnSettings != null) btnSettings.setVisibility(View.GONE);
        }
        if (layoutEditSaveActions != null) layoutEditSaveActions.setVisibility(View.GONE);
    }

    private void showEditProfileDialog() {
        SharedPreferences prefs = LocalProfileStore.prefs(this);
        String currentName = prefs.getString("name", "Loan Nguyễn Kim");
        String currentHeadline = prefs.getString("headline", getString(R.string.profile_student_status_default));
        String currentSchool = prefs.getString("university", "University of Information Technology");
        String currentMajor = prefs.getString("major", "Computer Networks and Communications");
        String currentBio = prefs.getString("bio", "I am a highly adaptable and challenge-driven individual.");
        String currentExpRole = prefs.getString("exp_role", "Chức danh");
        String currentExpOrg = prefs.getString("exp_org", "Tổ chức");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_profile_fields, null, false);
        EditText etName = dialogView.findViewById(R.id.et_edit_name);
        EditText etHeadline = dialogView.findViewById(R.id.et_edit_headline);
        EditText etSchool = dialogView.findViewById(R.id.et_edit_school);
        EditText etMajor = dialogView.findViewById(R.id.et_edit_major);
        EditText etBio = dialogView.findViewById(R.id.et_edit_bio);
        EditText etExpRole = dialogView.findViewById(R.id.et_edit_exp_role);
        EditText etExpOrg = dialogView.findViewById(R.id.et_edit_exp_org);

        if (etName != null) etName.setText(currentName);
        if (etHeadline != null) etHeadline.setText(currentHeadline);
        if (etSchool != null) etSchool.setText(currentSchool);
        if (etMajor != null) etMajor.setText(currentMajor);
        if (etBio != null) etBio.setText(currentBio);
        if (etExpRole != null) etExpRole.setText(currentExpRole);
        if (etExpOrg != null) etExpOrg.setText(currentExpOrg);

        new AlertDialog.Builder(this)
                .setTitle("Chỉnh sửa thông tin cá nhân")
                .setView(dialogView)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String name = etName != null ? etName.getText().toString().trim() : "";
                    String headline = etHeadline != null ? etHeadline.getText().toString().trim() : "";
                    String school = etSchool != null ? etSchool.getText().toString().trim() : "";
                    String major = etMajor != null ? etMajor.getText().toString().trim() : "";
                    String bio = etBio != null ? etBio.getText().toString().trim() : "";
                    String expRole = etExpRole != null ? etExpRole.getText().toString().trim() : "";
                    String expOrg = etExpOrg != null ? etExpOrg.getText().toString().trim() : "";

                    if (!TextUtils.isEmpty(name)) {
                        SharedPreferences.Editor editor = LocalProfileStore.prefs(this).edit();
                        editor.putString("name", name);
                        editor.putString("headline", headline);
                        editor.putString("university", school);
                        editor.putString("major", major);
                        editor.putString("bio", bio);
                        editor.putString("exp_role", expRole);
                        editor.putString("exp_org", expOrg);
                        editor.apply();

                        loadSavedProfileData();
                        Toast.makeText(this, "Đã cập nhật thông tin cá nhân thành công!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void importAvatar(Uri uri) {
        try {
            String imported = LocalAvatarStorage.importPhoto(getApplicationContext(), uri);
            if (imported != null) {
                avatarPath = imported;
                LocalProfileStore.prefs(this).edit().putString("avatar", avatarPath).apply();
                if (ivAvatar != null) {
                    LocalProfileStore.showAvatar(ivAvatar, avatarPath);
                }
                Toast.makeText(this, "Đã cập nhật ảnh đại diện mới!", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Không thể tải ảnh đại diện", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveProfileChanges() {
        isEditing = false;
        setupModeUI();
        loadSavedProfileData();
        Toast.makeText(this, "Đã lưu thay đổi!", Toast.LENGTH_SHORT).show();
    }

    private void cancelEditing() {
        isEditing = false;
        setupModeUI();
        loadSavedProfileData();
    }

    private void loadSavedProfileData() {
        SharedPreferences prefs = LocalProfileStore.prefs(this);
        String name = prefs.getString("name", "Loan Nguyễn Kim");
        String headline = prefs.getString("headline", getString(R.string.profile_student_status_default));
        String school = prefs.getString("university", "University of Information Technology");
        String major = prefs.getString("major", "Computer Networks and Communications");
        String bio = prefs.getString("bio", "I am a highly adaptable and challenge-driven individual.");
        String expRole = prefs.getString("exp_role", "Chức danh");
        String expOrg = prefs.getString("exp_org", "Tổ chức");
        String avatar = prefs.getString("avatar", "");

        if (tvName != null && !TextUtils.isEmpty(name)) {
            tvName.setText(name);
        }
        if (tvHeadline != null && !TextUtils.isEmpty(headline)) {
            tvHeadline.setText(headline);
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
        if (tvExpRole != null && !TextUtils.isEmpty(expRole)) {
            tvExpRole.setText(expRole);
        }
        if (tvExpOrg != null && !TextUtils.isEmpty(expOrg)) {
            tvExpOrg.setText(expOrg);
        }
        if (ivAvatar != null && !TextUtils.isEmpty(avatar)) {
            LocalProfileStore.showAvatar(ivAvatar, avatar);
        }
    }
}
