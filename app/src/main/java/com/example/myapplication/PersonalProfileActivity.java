package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.*;

public class PersonalProfileActivity extends AppCompatActivity {
    private boolean uploading;
    private int profileRevision;
    private final Map<String, EditText> fields = new LinkedHashMap<>();
    private AlertDialog editor;
    private final androidx.activity.result.ActivityResultLauncher<String> pickAvatar =
            registerForActivityResult(
                    new androidx.activity.result.contract.ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri == null || uploading || !ApiUi.requireLogin(this)) return;
                        uploading = true;
                        profileRevision++;
                        findViewById(R.id.iv_profile_avatar).setEnabled(false);
                        Toast.makeText(this, "Đang tải ảnh đại diện…", Toast.LENGTH_SHORT).show();
                        MobileFiles.avatar(
                                this,
                                uri,
                                url -> {
                                    profileRevision++;
                                    uploading = false;
                                    findViewById(R.id.iv_profile_avatar).setEnabled(true);
                                    ProfileStore.prefs(this)
                                            .edit()
                                            .putString("avatar", url)
                                            .apply();
                                    loadSavedProfileData();
                                    Toast.makeText(
                                                    this,
                                                    "Đã cập nhật ảnh đại diện.",
                                                    Toast.LENGTH_SHORT)
                                            .show();
                                },
                                message -> {
                                    uploading = false;
                                    findViewById(R.id.iv_profile_avatar).setEnabled(true);
                                    ApiUi.error(this, message);
                                });
                    });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        androidx.activity.EdgeToEdge.enable(this);
        setContentView(R.layout.activity_personal_profile);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    androidx.core.graphics.Insets bars =
                            insets.getInsets(
                                    androidx.core.view.WindowInsetsCompat.Type.systemBars());
                    v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return insets;
                });
        OriginalUi.clearProfileSamples(this);
        findViewById(R.id.btn_profile_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_profile_settings)
                .setOnClickListener(
                        v -> startActivity(new Intent(this, AccountSettingsActivity.class)));
        findViewById(R.id.layout_visitor_actions).setVisibility(View.GONE);
        findViewById(R.id.btn_edit_profile).setVisibility(View.VISIBLE);
        findViewById(R.id.btn_edit_profile).setOnClickListener(v -> editProfile(null));
        Button edit = findViewById(R.id.btn_follow_user);
        edit.setText("Chỉnh sửa hồ sơ");
        edit.setOnClickListener(v -> editProfile(null));
        Button search = findViewById(R.id.btn_message_user);
        search.setText("Tìm người dùng");
        search.setOnClickListener(
                v -> startActivity(new Intent(this, UserDirectoryActivity.class)));
        Button register = findViewById(R.id.btn_register_mentee);
        register.setText("Tìm mentor và đăng ký Mentee");
        register.setOnClickListener(
                v -> startActivity(new Intent(this, MentorDirectoryActivity.class)));
        findViewById(R.id.iv_profile_avatar)
                .setOnClickListener(
                        v -> {
                            if (ApiUi.requireLogin(this)) pickAvatar.launch("image/*");
                        });
        loadSavedProfileData();
        if (state != null && state.containsKey("edit_username")) editProfile(state);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!ApiUi.requireLogin(this)) return;
        final int revision = profileRevision;
        ApiUi.request(
                this,
                ApiClient.getApiService().getCurrentUser(ApiUi.bearer(this)),
                result -> {
                    if (result.getData() != null && !uploading && revision == profileRevision) {
                        ProfileStore.save(this, result.getData());
                        loadSavedProfileData();
                    }
                },
                message -> ApiUi.error(this, message));
    }

    private EditText field(
            LinearLayout box,
            String key,
            String title,
            String value,
            int limit,
            boolean multiline) {
        TextView label = new TextView(this);
        label.setText(title);
        box.addView(label);
        EditText input = new EditText(this);
        input.setHint(title);
        input.setText(value);
        input.setSingleLine(!multiline);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(limit)});
        if (key.equals("username"))
            input.setInputType(
                    android.text.InputType.TYPE_CLASS_TEXT
                            | android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        box.addView(input);
        fields.put(key, input);
        return input;
    }

    private void editProfile(Bundle draft) {
        if (editor != null && editor.isShowing()) return;
        fields.clear();
        SharedPreferences prefs = ProfileStore.prefs(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_profile_fields, null, false);
        String[] keys = {"full_name", "username", "bio", "university", "major", "skills"};
        int[] ids = {R.id.et_edit_name, R.id.et_edit_headline, R.id.et_edit_bio, R.id.et_edit_school, R.id.et_edit_major, R.id.et_edit_exp_role};
        String[] stored = {"name", "username", "bio", "university", "major", "skills"};
        int[] limits = {100, 31, 3000, 150, 150, 2430};
        for (int i = 0; i < keys.length; i++) {
            EditText input = dialogView.findViewById(ids[i]);
            input.setText(prefs.getString(stored[i], ""));
            input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(limits[i])});
            fields.put(keys[i], input);
        }
        fields.get("username").setHint("@username (3–30 ký tự)");
        fields.get("skills").setHint("Kỹ năng, phân cách bằng dấu phẩy");
        OriginalUi.replaceText(dialogView, "Dòng trạng thái (Headline / Tiêu đề phụ)", "Username");
        OriginalUi.replaceText(dialogView, "Kinh nghiệm - Chức danh", "Kỹ năng");
        EditText unsupported = dialogView.findViewById(R.id.et_edit_exp_org);
        android.view.ViewGroup parent = (android.view.ViewGroup) unsupported.getParent();
        int index = parent.indexOfChild(unsupported);
        parent.removeViewAt(index); parent.removeViewAt(index - 1);
        if (draft != null)
            for (Map.Entry<String, EditText> entry : fields.entrySet())
                entry.getValue()
                        .setText(
                                draft.getString(
                                        "edit_" + entry.getKey(),
                                        entry.getValue().getText().toString()));

        editor =
                new AlertDialog.Builder(this)
                        .setTitle("Chỉnh sửa hồ sơ")
                        .setView(dialogView)
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Lưu", null)
                        .create();
        editor.setOnShowListener(
                ignored -> editor.getButton(-1).setOnClickListener(v -> saveProfile()));
        editor.show();
    }

    private void saveProfile() {
        EditText username = fields.get("username"), name = fields.get("full_name");
        if (!UsernameText.valid(username.getText().toString())) {
            username.setError("Username cần 3–30 chữ cái không dấu, số hoặc gạch dưới.");
            return;
        }
        if (name.getText().toString().trim().isEmpty()) {
            name.setError("Vui lòng nhập họ tên.");
            return;
        }
        List<String> skills = new ArrayList<>();
        for (String part : fields.get("skills").getText().toString().split(",")) {
            String skill = part.trim();
            if (!skill.isEmpty() && !skills.contains(skill)) skills.add(skill);
        }
        if (skills.size() > 30 || skills.stream().anyMatch(s -> s.length() > 80)) {
            fields.get("skills").setError("Tối đa 30 kỹ năng, mỗi kỹ năng tối đa 80 ký tự.");
            return;
        }
        Map<String, Object> body = new HashMap<>();
        for (String key : Arrays.asList("full_name", "university", "major", "bio"))
            body.put(key, fields.get(key).getText().toString().trim());
        body.put("username", UsernameText.normalize(username.getText().toString()));
        body.put("skills", skills);
        editor.getButton(-1).setEnabled(false);
        editor.getButton(-2).setEnabled(false);
        editor.setCancelable(false);
        ApiUi.request(
                this,
                ApiClient.getApiService().updateProfile(ApiUi.bearer(this), body),
                result -> {
                    profileRevision++;
                    if (result.getData() != null) ProfileStore.save(this, result.getData());
                    loadSavedProfileData();
                    editor.dismiss();
                },
                message -> {
                    editor.getButton(-1).setEnabled(true);
                    editor.getButton(-2).setEnabled(true);
                    editor.setCancelable(true);
                    username.setError(message);
                });
    }

    private void text(int viewId, String value, String missing) {
        ((TextView) findViewById(viewId))
                .setText(value == null || value.trim().isEmpty() ? missing : value);
    }

    private void loadSavedProfileData() {
        SharedPreferences prefs = ProfileStore.prefs(this);
        text(R.id.tv_profile_name, ProfileStore.name(this), "Chưa cập nhật họ tên");
        text(
                R.id.tv_profile_student_status,
                UsernameText.display(prefs.getString("username", "")),
                "Chưa có username");
        text(R.id.tv_profile_bio, prefs.getString("bio", ""), "Chưa có giới thiệu");
        text(
                R.id.tv_education_school,
                prefs.getString("university", ""),
                "Chưa cập nhật trường học");
        text(R.id.tv_education_major, prefs.getString("major", ""), "Chưa cập nhật ngành học");
        text(R.id.tv_experience_role, prefs.getString("skills", ""), "Chưa cập nhật kỹ năng");
        findViewById(R.id.iv_profile_verified)
                .setVisibility(
                        prefs.getBoolean("verified_mentor", false) ? View.VISIBLE : View.GONE);
        RemoteImage.show(findViewById(R.id.iv_profile_avatar), prefs.getString("avatar", ""));
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        if (editor != null && editor.isShowing())
            for (Map.Entry<String, EditText> entry : fields.entrySet())
                state.putString("edit_" + entry.getKey(), entry.getValue().getText().toString());
        super.onSaveInstanceState(state);
    }
}
