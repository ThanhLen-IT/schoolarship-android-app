package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** Uses the existing password screen with current/new/confirmation fields. */
public class ChangePasswordActivity extends AppCompatActivity {
    private retrofit2.Call<?> request;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_set_new_password);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        if (!ApiUi.requireLogin(this)) {
            finish();
            return;
        }
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    androidx.core.graphics.Insets b =
                            insets.getInsets(
                                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                                            | androidx.core.view.WindowInsetsCompat.Type.ime());
                    v.setPadding(b.left, b.top, b.right, b.bottom);
                    return insets;
                });
        ((TextView) findViewById(R.id.tv_set_password_title)).setText("Đổi mật khẩu");
        ((TextView) findViewById(R.id.tv_set_password_subtitle))
                .setText(
                        "Nhập mật khẩu hiện tại để xác nhận. Sau khi đổi, bạn cần đăng nhập lại"
                            + " trên các thiết bị.");
        EditText current = findViewById(R.id.et_reset_token),
                next = findViewById(R.id.et_new_password),
                confirm = findViewById(R.id.et_confirm_password);
        current.setHint("Mật khẩu hiện tại");
        current.setInputType(129);
        for (EditText field : new EditText[] {current, next, confirm}) field.setSaveEnabled(false);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        Button submit = findViewById(R.id.btn_update_password);
        submit.setOnClickListener(
                v -> {
                    String old = current.getText().toString(), value = next.getText().toString();
                    if (old.isEmpty()) {
                        current.setError("Nhập mật khẩu hiện tại.");
                        return;
                    }
                    int bytes = value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
                    if (bytes < 8 || bytes > 72 || value.equals(old)) {
                        next.setError("Mật khẩu mới phải khác mật khẩu cũ, dài 8–72 byte UTF-8.");
                        return;
                    }
                    if (!value.equals(confirm.getText().toString())) {
                        confirm.setError("Mật khẩu không khớp.");
                        return;
                    }
                    java.util.Map<String, String> body = MobileForms.body("current_password", old);
                    body.put("new_password", value);
                    submit.setEnabled(false);
                    request =
                            ApiUi.request(
                                    this,
                                    ApiClient.getApiService()
                                            .changePassword(ApiUi.bearer(this), body),
                                    r -> {
                                        current.setText("");
                                        next.setText("");
                                        confirm.setText("");
                                        SessionStore.clear(this);
                                        startActivity(
                                                new Intent(
                                                                this,
                                                                PasswordChangeSuccessActivity.class)
                                                        .addFlags(
                                                                Intent.FLAG_ACTIVITY_NEW_TASK
                                                                        | Intent
                                                                                .FLAG_ACTIVITY_CLEAR_TASK));
                                        finish();
                                    },
                                    m -> {
                                        submit.setEnabled(true);
                                        ApiUi.error(this, m);
                                    });
                });
    }

    @Override
    protected void onDestroy() {
        if (request != null) request.cancel();
        super.onDestroy();
    }
}
