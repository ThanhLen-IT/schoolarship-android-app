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
    private Button submit, choose;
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
        MobileScreen ui = new MobileScreen(this, "Báo cáo kết quả học bổng");
        LinearLayout card = ui.card();
        ui.text(card, "Hồ sơ mentoring #" + application, 20);
        ui.text(
                card,
                "Chỉ báo cáo kết quả đã có thông báo chính thức. Admin sẽ kiểm tra PDF trước khi"
                    + " xác nhận; việc tự báo cáo chưa làm thay đổi xếp hạng mentor.",
                14);
        outcome = new Spinner(this);
        outcome.setAdapter(
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_dropdown_item,
                        new String[] {"Đạt học bổng", "Không đạt học bổng"}));
        card.addView(outcome);
        filename = ui.text(card, "Chưa chọn minh chứng", 14);
        choose =
                ui.button(
                        card,
                        "Chọn minh chứng PDF (tối đa 5 MB)",
                        () -> picker.launch(new String[] {"application/pdf"}));
        note = new EditText(this);
        note.setHint("Ghi chú cho admin (không bắt buộc)");
        note.setMinLines(3);
        note.setFilters(
                new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(2000)});
        card.addView(note);
        submit = ui.button(card, "Gửi minh chứng", () -> send());
        if (state != null) {
            outcome.setSelection(state.getInt("outcome", 0));
            note.setText(state.getString("note", ""));
            String uri = state.getString("evidence");
            if (uri != null) {
                evidence = Uri.parse(uri);
                filename.setText("Đã chọn minh chứng PDF");
            }
        }
        ui.ready(false);
    }

    private void setBusy(boolean value) {
        busy = value;
        submit.setEnabled(!value);
        choose.setEnabled(!value);
        note.setEnabled(!value);
        outcome.setEnabled(!value);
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
