package com.example.myapplication;

import android.net.Uri;
import android.os.Bundle;
import android.widget.*;

public class MenteeRegistrationActivity extends androidx.appcompat.app.AppCompatActivity {
    private String mentor, scholarship;
    private Uri cv;
    private EditText intro, reason;
    private Button apply;
    private TextView filename;
    private boolean allowed;
    private final androidx.activity.result.ActivityResultLauncher<String[]> pick =
            registerForActivityResult(
                    new androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri == null) return;
                        cv = uri;
                        try {
                            getContentResolver()
                                    .takePersistableUriPermission(
                                            uri,
                                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (SecurityException ignored) {
                        }
                        filename.setText("Đã chọn CV PDF");
                    });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        mentor = getIntent().getStringExtra("mentor_id");
        scholarship = getIntent().getStringExtra("scholarship_id");
        if (mentor == null || scholarship == null || mentor.isEmpty() || scholarship.isEmpty()) {
            startActivity(new android.content.Intent(this, MentorDirectoryActivity.class));
            finish();
            return;
        }
        OriginalUi.mount(
                this, R.layout.activity_mentee_registration, R.id.btn_back_mentee_registration);
        intro = findViewById(R.id.et_self_introduction);
        reason = findViewById(R.id.et_mentor_reason);
        intro.setFilters(
                new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(3000)});
        filename = findViewById(R.id.tv_cv_filename);
        apply = findViewById(R.id.btn_submit_mentee_registration);
        apply.setEnabled(false);
        apply.setOnClickListener(v -> apply());
        findViewById(R.id.btn_upload_cv)
                .setOnClickListener(
                        v -> {
                            if (ApiUi.requireLogin(this))
                                pick.launch(new String[] {"application/pdf"});
                        });
        android.content.SharedPreferences prefs = ProfileStore.prefs(this);
        bind(R.id.et_full_name, prefs.getString("name", ""));
        bind(R.id.et_university, prefs.getString("university", ""));
        bind(R.id.et_gmail, new TokenManager(this).getUserEmail());
        bind(R.id.et_target_scholarship, getIntent().getStringExtra("scholarship_title"));
        // The application API accepts CV and introduction. Do not pretend to save unrelated profile
        // fields.
        for (int id : new int[] {R.id.et_location, R.id.et_birth_year, R.id.et_phone_number})
            bind(id, "");
        ((TextView) findViewById(R.id.tv_selected_country)).setText("Chưa cập nhật");
        ((TextView) findViewById(R.id.tv_selected_gender)).setText("Chưa cập nhật");
        if (state != null) {
            intro.setText(state.getString("intro", ""));
            reason.setText(state.getString("reason", ""));
            String uri = state.getString("cv");
            if (uri != null) {
                cv = Uri.parse(uri);
                filename.setText("Đã chọn CV PDF");
            }
        }
        if (ApiUi.requireLogin(this))
            ApiUi.request(
                    this,
                    ApiClient.getApiService().mentor(mentor, scholarship),
                    r -> {
                        allowed =
                                r.getData() != null
                                        && r.getData().mentor != null
                                        && r.getData().mentor.canApplyForMentoring();
                        apply.setEnabled(allowed);
                        if (!allowed)
                            ApiUi.error(this, "Học bổng đã hết hạn hoặc chưa thể nhận hồ sơ mới.");
                    },
                    m -> ApiUi.error(this, m));
    }

    private void bind(int id, String text) {
        EditText field = findViewById(id);
        field.setText(text == null ? "" : text);
        field.setHint("Chưa cập nhật");
        field.setKeyListener(null);
    }

    private void apply() {
        if (!allowed || !ApiUi.requireLogin(this)) return;
        if (cv == null) {
            ApiUi.error(this, "Vui lòng chọn CV PDF.");
            return;
        }
        apply.setEnabled(false);
        String note = (reason.getText().toString() + "\n" + intro.getText().toString()).trim();
        if (note.length() > 3000) {
            ApiUi.error(this, "Giới thiệu và mục tiêu tối đa 3000 ký tự.");
            apply.setEnabled(true);
            return;
        }
        MobileFiles.pdf(
                this,
                cv,
                bytes -> {
                    okhttp3.MultipartBody.Part file =
                            okhttp3.MultipartBody.Part.createFormData(
                                    "cv",
                                    "cv.pdf",
                                    okhttp3.RequestBody.create(
                                            okhttp3.MediaType.parse("application/pdf"), bytes));
                    ApiUi.request(
                            this,
                            ApiClient.getApiService()
                                    .apply(
                                            ApiUi.bearer(this),
                                            MobileFiles.value(mentor),
                                            MobileFiles.value(scholarship),
                                            MobileFiles.value(note),
                                            file),
                            r -> {
                                apply.setEnabled(true);
                                ApiUi.error(
                                        this,
                                        "Đã gửi hồ sơ. Bạn có thể theo dõi ở Hồ sơ mentoring.");
                                finish();
                                startActivity(
                                        new android.content.Intent(
                                                this, MyApplicationsActivity.class));
                            },
                            m -> {
                                apply.setEnabled(true);
                                ApiUi.error(this, m);
                            });
                },
                m -> {
                    apply.setEnabled(true);
                    ApiUi.error(this, m);
                });
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        if (intro != null) b.putString("intro", intro.getText().toString());
        if (reason != null) b.putString("reason", reason.getText().toString());
        if (cv != null) b.putString("cv", cv.toString());
        super.onSaveInstanceState(b);
    }
}
