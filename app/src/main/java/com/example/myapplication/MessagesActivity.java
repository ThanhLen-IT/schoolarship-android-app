package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;

import java.util.*;

public class MessagesActivity extends androidx.appcompat.app.AppCompatActivity {
    private OriginalListScreen ui;
    private int page = 0, pages = 0;
    private boolean loading, refreshPending;
    private final RealtimeClient.Listener realtime =
            (event, data) -> {
                if ("new_message".equals(event) || "connected".equals(event)) {
                    if (loading) refreshPending = true;
                    else load(1);
                }
            };

    @Override
    protected void onStart() {
        super.onStart();
        RealtimeClient.get().add(realtime);
    }

    @Override
    protected void onStop() {
        RealtimeClient.get().remove(realtime);
        super.onStop();
    }

    private final List<MobileData.Conversation> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui =
                new OriginalListScreen(
                        this, R.layout.activity_messages, R.id.recycler_conversations, 0);
        findViewById(R.id.recycler_contact_avatars).setVisibility(android.view.View.GONE);
        findViewById(R.id.iv_header_avatar)
                .setOnClickListener(
                        v -> startActivity(new Intent(this, PersonalProfileActivity.class)));
        android.widget.EditText search = findViewById(R.id.et_messages_search);
        search.addTextChangedListener(
                new android.text.TextWatcher() {
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        render();
                    }

                    public void afterTextChanged(android.text.Editable s) {}
                });
    }

    private retrofit2.Call<ApiResponse<List<MobileData.Conversation>>> request;

    @Override
    protected void onResume() {
        super.onResume();
        if (ApiUi.requireLogin(this)) load(1);
    }

    private void load(int requestedPage) {
        if (loading) return;
        loading = true;
        ui.loading();
        request =
                ApiUi.request(
                        this,
                        ApiClient.getApiService()
                                .conversations(ApiUi.bearer(this), requestedPage, 20),
                        result -> {
                            loading = false;
                            page = requestedPage;
                            pages = result.getTotalPages() == null ? page : result.getTotalPages();
                            if (requestedPage == 1) items.clear();
                            if (result.getData() != null) items.addAll(result.getData());
                            render();
                            if (refreshPending) {
                                refreshPending = false;
                                load(1);
                            }
                        },
                        message -> {
                            loading = false;
                            ui.failed(message, () -> load(requestedPage));
                        });
    }

    @Override
    protected void onDestroy() {
        if (request != null) request.cancel();
        super.onDestroy();
    }

    private void render() {
        String term =
                ((android.widget.EditText) findViewById(R.id.et_messages_search))
                        .getText()
                        .toString()
                        .toLowerCase(java.util.Locale.ROOT);
        List<OriginalListScreen.Row> rows = new ArrayList<>();
        for (MobileData.Conversation c : items) {
            if (c.peer_name == null
                    || !c.peer_name.toLowerCase(java.util.Locale.ROOT).contains(term)) continue;
            rows.add(
                    new OriginalListScreen.Row(
                            R.layout.item_conversation,
                            row -> {
                                OriginalListScreen.text(row, R.id.tv_conv_name, c.peer_name);
                                OriginalListScreen.text(row, R.id.tv_conv_preview, c.last_message);
                                OriginalListScreen.text(
                                        row,
                                        R.id.tv_conv_time,
                                        OriginalUi.date(c.last_message_at, "HH:mm"));
                                RemoteImage.show(
                                        row.findViewById(R.id.iv_conv_avatar), c.avatar_url);
                                row.findViewById(R.id.view_conv_online_dot)
                                        .setVisibility(android.view.View.GONE);
                                row.findViewById(R.id.view_unread_dot)
                                        .setVisibility(
                                                c.unread_count > 0
                                                        ? android.view.View.VISIBLE
                                                        : android.view.View.GONE);
                                row.setOnClickListener(
                                        v ->
                                                startActivity(
                                                        new Intent(this, ChatDetailActivity.class)
                                                                .putExtra("conversation_id", c.id)
                                                                .putExtra(
                                                                        EXTRA_NAME, c.peer_name)));
                            }));
        }
        ui.rows(rows);
        ui.more(page < pages, "Tải thêm", () -> load(page + 1));
        ui.ready(rows.isEmpty());
    }

    static final String EXTRA_NAME = "peer_name";
}
