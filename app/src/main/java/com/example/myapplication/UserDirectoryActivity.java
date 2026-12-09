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
    private OriginalListScreen ui;
    private EditText query;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable search = () -> load(1);
    private retrofit2.Call<ApiResponse<List<UserProfile>>> request;
    private final List<UserProfile> users = new ArrayList<>();
    private int page, pages;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui =
                new OriginalListScreen(
                        this, R.layout.activity_messages, R.id.recycler_conversations, 0);
        OriginalUi.replaceText(findViewById(R.id.main), "CHAT", "Tìm người dùng");
        findViewById(R.id.recycler_contact_avatars).setVisibility(android.view.View.GONE);
        findViewById(R.id.iv_header_avatar).setOnClickListener(v -> finish());
        if (!ApiUi.requireLogin(this)) {
            finish();
            return;
        }
        query = findViewById(R.id.et_messages_search);
        query.setSingleLine(true);
        query.setHint("Nhập @username hoặc họ tên (ít nhất 2 ký tự)");

        query.addTextChangedListener(
                new TextWatcher() {
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        if (request != null) request.cancel();
                        handler.removeCallbacks(search);
                        handler.postDelayed(search, 350);
                    }

                    public void afterTextChanged(Editable s) {}
                });
        ui.ready(true);
    }

    private void load(int requestedPage) {
        String term = query.getText().toString().trim();
        if (UsernameText.normalize(term).length() < 2) {
            users.clear();
            ui.rows(new ArrayList<>());
            ui.ready(true);
            return;
        }
        if (request != null) request.cancel();
        ui.loading();
        request =
                ApiUi.request(
                        this,
                        ApiClient.getApiService()
                                .searchUsers(ApiUi.bearer(this), term, requestedPage, 20),
                        r -> {
                            if (!term.equals(query.getText().toString().trim())) return;
                            if (requestedPage == 1) users.clear();
                            if (r.getData() != null) users.addAll(r.getData());
                            page = requestedPage;
                            pages = r.getTotalPages() == null ? page : r.getTotalPages();
                            render();
                        },
                        m -> ui.failed(m, () -> load(requestedPage)));
    }

    private void render() {
        ui.rows(new ArrayList<>());
        List<OriginalListScreen.Row> rows = new ArrayList<>();
        for (UserProfile user : users)
            rows.add(
                    new OriginalListScreen.Row(
                            R.layout.item_conversation,
                            row -> {
                                OriginalListScreen.text(
                                        row,
                                        R.id.tv_conv_name,
                                        UsernameText.name(user.getFullName(), user.getUsername()));
                                OriginalListScreen.text(
                                        row, R.id.tv_conv_preview, user.getUniversity());
                                OriginalListScreen.text(
                                        row,
                                        R.id.tv_conv_time,
                                        getIntent().getBooleanExtra("select_username", false)
                                                ? "Nhắc tên"
                                                : "");
                                RemoteImage.show(
                                        row.findViewById(R.id.iv_conv_avatar), user.getAvatarUrl());
                                row.findViewById(R.id.view_unread_dot)
                                        .setVisibility(android.view.View.GONE);
                                row.findViewById(R.id.view_conv_online_dot)
                                        .setVisibility(android.view.View.GONE);
                                row.setOnClickListener(
                                        v -> {
                                            if (getIntent()
                                                    .getBooleanExtra("select_username", false)) {
                                                setResult(
                                                        RESULT_OK,
                                                        new Intent()
                                                                .putExtra(
                                                                        "username",
                                                                        user.getUsername()));
                                                finish();
                                            } else
                                                startActivity(
                                                        new Intent(
                                                                        this,
                                                                        PublicProfileActivity.class)
                                                                .putExtra("user_id", user.getId()));
                                        });
                            }));
        ui.rows(rows);
        ui.more(page < pages, "Tải thêm", () -> load(page + 1));
        ui.ready(users.isEmpty());
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(search);
        if (request != null) request.cancel();
        super.onDestroy();
    }
}
