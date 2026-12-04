package com.example.myapplication;

import android.net.Uri;
import android.os.Bundle;
import android.widget.*;

/** Mentee reports a scholarship result; ranking changes only after admin review. */
public class SubmitOutcomeActivity extends androidx.appcompat.app.AppCompatActivity {
    private String application;
    private Uri evidence;
    private TextView filename;
    private EditText note;
    private Spinner outcome;
    private Button submit;
    private android.view.View choose;
    private androidx.appcompat.app.AlertDialog details;
    private boolean busy;
    private final androidx.activity.result.ActivityResultLauncher<String[]> picker =
            registerForActivityResult(
                    new androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri == null) return;
                        evidence = uri;
                        try {
                            getContentResolver()
                                    .takePersistableUriPermission(
                                            uri,
                                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (SecurityException ignored) {
                        }
                        filename.setText("Đã chọn minh chứng PDF");
                    });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!ApiUi.requireLogin(this)) {
            finish();
            return;
        }
        application = getIntent().getStringExtra("application_id");
        if (application == null || application.isEmpty()) {
            finish();
            return;
        }
        OriginalUi.mount(
                this, R.layout.activity_submit_verification, R.id.btn_back_submit_verification);
        OriginalUi.replaceText(
                findViewById(R.id.main),
                getString(R.string.submit_verification_title),
                "Báo cáo kết quả học bổng");
        ((TextView) findViewById(R.id.tv_selected_scholarship_title))
                .setText("Hồ sơ mentoring #" + application);
        ((TextView) findViewById(R.id.tv_selected_institution_name))
                .setText("Chờ admin kiểm tra và xác nhận");
        outcome = new Spinner(this);
        outcome.setAdapter(
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_dropdown_item,
                        new String[] {"Đạt học bổng", "Không đạt học bổng"}));

        filename = findViewById(R.id.tv_upload_title);
        choose = findViewById(R.id.layout_upload_area);
        choose.setOnClickListener(v -> picker.launch(new String[] {"application/pdf"}));
        note = new EditText(this);
        note.setHint("Ghi chú cho admin (không bắt buộc)");
        note.setMinLines(3);
        note.setFilters(
                new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(2000)});

        submit = findViewById(R.id.btn_submit_document);
        submit.setEnabled(true);
        submit.setText("Gửi minh chứng");
        submit.setOnClickListener(v -> confirmDetails());
        if (state != null) {
            outcome.setSelection(state.getInt("outcome", 0));
            note.setText(state.getString("note", ""));
            String uri = state.getString("evidence");
            if (uri != null) {
                evidence = Uri.parse(uri);
                filename.setText("Đã chọn minh chứng PDF");
            }
        }
    }

    private void confirmDetails() {
        if (busy) return;
        if (evidence == null) {
            ApiUi.error(this, "Vui lòng chọn minh chứng PDF.");
            return;
        }
        if (outcome.getParent() != null)
            ((android.view.ViewGroup) outcome.getParent()).removeView(outcome);
        if (note.getParent() != null) ((android.view.ViewGroup) note.getParent()).removeView(note);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(20 * getResources().getDisplayMetrics().density);
        box.setPadding(padding, padding, padding, padding);
        box.addView(outcome);
        box.addView(note);
        details =
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Kết quả báo cáo")
                        .setMessage(
                                "Kết quả chỉ được xác nhận sau khi admin kiểm tra PDF; tự báo cáo"
                                    + " chưa làm thay đổi xếp hạng mentor.")
                        .setView(box)
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Gửi minh chứng", null)
                        .create();
        details.setOnShowListener(x -> details.getButton(-1).setOnClickListener(v -> send()));
        details.show();
    }

    private void setBusy(boolean value) {
        busy = value;
        submit.setEnabled(!value);
        choose.setEnabled(!value);
        note.setEnabled(!value);
        outcome.setEnabled(!value);
        if (details != null && details.isShowing()) {
            details.getButton(-1).setEnabled(!value);
            details.getButton(-2).setEnabled(!value);
            details.setCancelable(!value);
        }
        submit.setText(value ? "Đang gửi…" : "Gửi minh chứng");
    }

    private void send() {
        if (busy) return;
        if (evidence == null) {
            ApiUi.error(this, "Vui lòng chọn minh chứng PDF.");
            return;
        }
        String reported = outcome.getSelectedItemPosition() == 0 ? "awarded" : "not_awarded";
        String message = note.getText().toString();
        setBusy(true);
        MobileFiles.pdf(
                this,
                evidence,
                bytes -> {
                    okhttp3.MultipartBody.Part file =
                            okhttp3.MultipartBody.Part.createFormData(
                                    "evidence_file",
                                    "outcome.pdf",
                                    okhttp3.RequestBody.create(
                                            okhttp3.MediaType.parse("application/pdf"), bytes));
                    ApiUi.request(
                            this,
                            ApiClient.getApiService()
                                    .submitOutcome(
                                            ApiUi.bearer(this),
                                            application,
                                            MobileFiles.value(reported),
                                            MobileFiles.value(message),
                                            file),
                            r -> {
                                ApiUi.error(this, "Đã gửi minh chứng, chờ admin xác nhận.");
                                if (details != null) details.dismiss();
                                finish();
                            },
                            failure -> {
                                setBusy(false);
                                ApiUi.error(this, failure);
                            });
                },
                failure -> {
                    setBusy(false);
                    ApiUi.error(this, failure);
                });
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        if (outcome != null) {
            state.putInt("outcome", outcome.getSelectedItemPosition());
            state.putString("note", note.getText().toString());
            if (evidence != null) state.putString("evidence", evidence.toString());
        }
        super.onSaveInstanceState(state);
    }
}
