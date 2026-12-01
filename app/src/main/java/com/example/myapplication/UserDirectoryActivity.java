package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import java.util.ArrayList;
import java.util.List;

public class UserDirectoryActivity extends androidx.appcompat.app.AppCompatActivity {
    private MobileScreen ui;
    private EditText query;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable search = () -> load(1);
    private retrofit2.Call<ApiResponse<List<UserProfile>>> request;
    private final List<UserProfile> users = new ArrayList<>();
    private int page, pages;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new MobileScreen(this, "Tìm người dùng");
        if (!ApiUi.requireLogin(this)) { finish(); return; }
        query = new EditText(this);
        query.setSingleLine(true);
        query.setHint("Nhập @username hoặc họ tên (ít nhất 2 ký tự)");
        ui.root.addView(query, 1);
        query.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (request != null) request.cancel();
                handler.removeCallbacks(search); handler.postDelayed(search, 350);
            }
            public void afterTextChanged(Editable s) {}
        });
        ui.state.setText("Nhập tên để tìm tài khoản.");
    }
    private void load(int requestedPage) {
        String term = query.getText().toString().trim();
        if (UsernameText.normalize(term).length() < 2) {
            users.clear(); ui.rows.removeAllViews(); ui.ready(true); return;
        }
        if (request != null) request.cancel();
        ui.loading();
        request = ApiUi.request(this, ApiClient.getApiService().searchUsers(ApiUi.bearer(this), term, requestedPage, 20), r -> {
            if (!term.equals(query.getText().toString().trim())) return;
            if (requestedPage == 1) users.clear();
            if (r.getData() != null) users.addAll(r.getData());
            page = requestedPage; pages = r.getTotalPages() == null ? page : r.getTotalPages();
            render();
        }, m -> ui.failed(m, () -> load(requestedPage)));
    }
    private void render() {
        ui.rows.removeAllViews();
        for (UserProfile user : users) {
            android.widget.LinearLayout row = ui.card();
            ui.text(row, UsernameText.name(user.getFullName(), user.getUsername()), 18);
            ui.text(row, user.getUniversity(), 14);
            ui.button(row, getIntent().getBooleanExtra("select_username", false) ? "Nhắc tên" : "Xem hồ sơ", () -> {
                if (getIntent().getBooleanExtra("select_username", false)) {
                    setResult(RESULT_OK, new Intent().putExtra("username", user.getUsername())); finish();
                } else startActivity(new Intent(this, PublicProfileActivity.class).putExtra("user_id", user.getId()));
            });
        }
        if (page < pages) ui.button(ui.rows, "Tải thêm", () -> load(page + 1));
        ui.ready(users.isEmpty());
    }
    @Override protected void onDestroy() {
        handler.removeCallbacks(search); if (request != null) request.cancel(); super.onDestroy();
    }
}
