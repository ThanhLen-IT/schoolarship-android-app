package com.example.myapplication;

import android.os.*;
import android.widget.*;

import java.util.*;

public class ChatDetailActivity extends androidx.appcompat.app.AppCompatActivity {
    public static final String EXTRA_CHAT_NAME = "extra_chat_name",
            EXTRA_CHAT_AVATAR = "extra_chat_avatar";
    private OriginalListScreen ui;
    private String cid, self, latest, oldest, pendingKey, peerAvatar;
    private boolean loading, older = true, sending, active, refreshPending;
    private final Handler poll = new Handler(Looper.getMainLooper());
    private final Runnable refresh = () -> load(false);
    private final RealtimeClient.Listener realtime =
            (event, data) -> {
                if ("connected".equals(event)
                        || ("new_message".equals(event)
                                && data != null
                                && java.util.Objects.equals(
                                        cid, data.optString("conversation_id")))) {
                    if (loading) refreshPending = true;
                    else load(false);
                }
                if ("disconnected".equals(event)) {
                    poll.removeCallbacks(refresh);
                    poll.postDelayed(refresh, 10000);
                }
            };
    private EditText input;
    private android.view.View send;
    private final List<MobileData.Message> items = new ArrayList<>();
    private retrofit2.Call<?> activeCall;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        cid = getIntent().getStringExtra("conversation_id");
        ui =
                new OriginalListScreen(
                        this, R.layout.activity_chat_detail, R.id.message_list, R.id.btn_back);
        if (cid == null) {
            finish();
            return;
        }
        String peer = getIntent().getStringExtra("peer_name");
        if (peer == null) peer = getIntent().getStringExtra(EXTRA_CHAT_NAME);
        ((TextView) findViewById(R.id.tv_chat_name)).setText(peer == null ? "Trò chuyện" : peer);
        // Presence is not supplied by this API; do not claim the peer is online.
        ((android.view.View) findViewById(R.id.tv_chat_status).getParent())
                .setVisibility(android.view.View.GONE);
        peerAvatar = getIntent().getStringExtra("peer_avatar_url");
        RemoteImage.show(findViewById(R.id.iv_chat_avatar), peerAvatar);
        input = findViewById(R.id.et_message);
        input.setFilters(
                new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(4000)});
        send = findViewById(R.id.btn_send);
        send.setOnClickListener(v -> send());
        ui.list.addOnScrollListener(
                new androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
                    @Override
                    public void onScrolled(
                            androidx.recyclerview.widget.RecyclerView list, int dx, int dy) {
                        if (dy < 0 && !list.canScrollVertically(-1) && older && !loading)
                            load(true);
                    }
                });
        if (b != null) {
            pendingKey = b.getString("pending_key");
            input.setText(b.getString("draft", ""));
            if (pendingKey != null) input.setEnabled(false);
        }
        ApiUi.request(
                this,
                ApiClient.getApiService().getCurrentUser(ApiUi.bearer(this)),
                r -> {
                    if (r.getData() != null) {
                        self = r.getData().getId();
                        render(false);
                    }
                },
                m -> ApiUi.error(this, m));
    }

    @Override
    protected void onStart() {
        super.onStart();
        active = true;
        RealtimeClient.get().add(realtime);
        RealtimeClient.get().conversation(cid);
        if (ApiUi.requireLogin(this)) load(false);
    }

    private void load(boolean before) {
        if (loading || !active) return;
        loading = true;
        if (items.isEmpty()) ui.loading();
        String cursor = before ? oldest : null;
        activeCall =
                ApiUi.request(
                        this,
                        ApiClient.getApiService()
                                .messages(
                                        ApiUi.bearer(this),
                                        cid,
                                        cursor,
                                        before ? null : latest,
                                        50),
                        r -> {
                            loading = false;
                            List<MobileData.Message> data =
                                    r.getData() == null ? Collections.emptyList() : r.getData();
                            boolean initial = items.isEmpty();
                            Set<String> ids = new HashSet<>();
                            for (MobileData.Message m : items) ids.add(m.id);
                            List<MobileData.Message> fresh = new ArrayList<>();
                            for (MobileData.Message m : data) if (ids.add(m.id)) fresh.add(m);
                            if (before) items.addAll(0, fresh);
                            else items.addAll(fresh);
                            if (before || initial) older = r.hasMore();
                            if (!items.isEmpty()) {
                                oldest = items.get(0).id;
                                latest = items.get(items.size() - 1).id;
                                ApiUi.request(
                                        this,
                                        ApiClient.getApiService()
                                                .readConversation(
                                                        ApiUi.bearer(this),
                                                        cid,
                                                        MobileForms.body("through_id", latest)),
                                        x -> {},
                                        m -> {});
                            }
                            for (MobileData.Message message : items) {
                                if (!sending
                                        && pendingKey != null
                                        && pendingKey.equals(message.client_message_id)) {
                                    pendingKey = null;
                                    input.setText("");
                                    input.setEnabled(true);
                                    break;
                                }
                            }
                            render(!before && !fresh.isEmpty());
                            poll.removeCallbacks(refresh);
                            if (active
                                    && (refreshPending || (!before && !initial && r.hasMore()))) {
                                refreshPending = false;
                                poll.post(refresh);
                            } else if (active && !RealtimeClient.get().connected())
                                poll.postDelayed(refresh, 10000);
                        },
                        m -> {
                            loading = false;
                            ui.failed(m, () -> load(false));
                            poll.removeCallbacks(refresh);
                            if (active) poll.postDelayed(refresh, 10000);
                        });
    }

    private void render(boolean bottom) {
        androidx.recyclerview.widget.LinearLayoutManager manager =
                (androidx.recyclerview.widget.LinearLayoutManager) ui.list.getLayoutManager();
        int first = manager.findFirstVisibleItemPosition();
        android.view.View anchor = first < 0 ? null : manager.findViewByPosition(first);
        int offset = anchor == null ? 0 : anchor.getTop();
        List<OriginalListScreen.Row> rows = new ArrayList<>();
        for (MobileData.Message m : items) {
            rows.add(
                    new OriginalListScreen.Row(
                            Objects.equals(self, m.sender_id)
                                    ? R.layout.item_chat_outgoing
                                    : R.layout.item_chat_incoming,
                            row -> {
                                if (row.findViewById(R.id.iv_sender_avatar) != null)
                                    RemoteImage.show(
                                            row.findViewById(R.id.iv_sender_avatar), peerAvatar);
                                OriginalListScreen.text(row, R.id.tv_message_text, m.message);
                                OriginalListScreen.text(
                                        row,
                                        R.id.tv_message_time,
                                        OriginalUi.date(m.created_at, "HH:mm"));
                            }));
        }
        ui.rows(rows);
        ui.more(older && !items.isEmpty(), "Tin nhắn cũ hơn", () -> load(true));
        ui.ready(items.isEmpty());
        if (bottom && !items.isEmpty())
            ui.list.post(() -> manager.scrollToPositionWithOffset(items.size() - 1, 0));
        else if (first >= 0) manager.scrollToPositionWithOffset(first, offset);
    }

    private void send() {
        String value = input.getText().toString().trim();
        if (value.isEmpty() || sending) return;
        if (pendingKey == null) pendingKey = UUID.randomUUID().toString();
        Map<String, String> body = MobileForms.body("message", value);
        body.put("client_message_id", pendingKey);
        sending = true;
        send.setEnabled(false);
        input.setEnabled(false);
        ApiUi.request(
                this,
                ApiClient.getApiService().sendMessage(ApiUi.bearer(this), cid, body),
                r -> {
                    sending = false;
                    send.setEnabled(true);
                    input.setEnabled(true);
                    input.setText("");
                    pendingKey = null;
                    load(false);
                },
                m -> {
                    sending = false;
                    send.setEnabled(true);
                    input.setEnabled(false);
                    ui.failed(m, () -> send());
                });
    }

    @Override
    protected void onStop() {
        active = false;
        RealtimeClient.get().remove(realtime);
        RealtimeClient.get().conversation(null);
        poll.removeCallbacksAndMessages(null);
        if (activeCall != null) activeCall.cancel();
        loading = false;
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        b.putString("draft", input.getText().toString());
        b.putString("pending_key", pendingKey);
        super.onSaveInstanceState(b);
    }
}
