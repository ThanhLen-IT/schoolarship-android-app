package com.example.myapplication;

import android.app.Activity;
import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.*;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.*;

/** Latest design's bottom sheet; API data only, retry retains the user's draft. */
final class CommentsBottomSheet {
    private final Activity owner;
    private final CommunityPost post;
    private final String scholarshipId;
    private final BottomSheetDialog dialog;
    private final List<PostComment> items = new ArrayList<>();
    private final TextView title;
    private final EditText input;
    private final View send;
    private final RecyclerView list;
    private final Runnable changed;
    private int page, pages = 1;
    private boolean loading;
    private String replyToUser = null;
    private final View replyIndicator;
    private final TextView replyTargetText;

    private final RecyclerView.Adapter<RecyclerView.ViewHolder> adapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        public int getItemCount() { return items.size(); }
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            return new RecyclerView.ViewHolder(LayoutInflater.from(owner).inflate(R.layout.item_comment_row, parent, false)) {};
        }
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            PostComment row = items.get(position);
            OriginalListScreen.text(holder.itemView, R.id.tv_comment_author, row.user_name);
            
            if (row.reply_to_name != null && !row.reply_to_name.isEmpty()) {
                OriginalListScreen.text(holder.itemView, R.id.tv_comment_text, "Trả lời @" + row.reply_to_name + ": " + row.content);
            } else {
                OriginalListScreen.text(holder.itemView, R.id.tv_comment_text, row.content);
            }

            OriginalListScreen.text(holder.itemView, R.id.tv_comment_time, OriginalUi.date(row.created_at, "dd/MM/yyyy HH:mm"));
            RemoteImage.show(holder.itemView.findViewById(R.id.iv_comment_avatar), row.user_avatar);

            View btnReply = holder.itemView.findViewById(R.id.btn_reply_comment);
            if (btnReply != null) {
                btnReply.setOnClickListener(v -> {
                    replyToUser = row.user_name;
                    if (replyIndicator != null) replyIndicator.setVisibility(View.VISIBLE);
                    if (replyTargetText != null) replyTargetText.setText("Đang trả lời " + row.user_name);
                    if (input != null) {
                        input.requestFocus();
                        input.setHint("Trả lời @" + row.user_name + "...");
                    }
                });
            }
        }
    };
    static void show(Activity owner, CommunityPost post, Runnable changed) { new CommentsBottomSheet(owner, post, null, changed); }
    static void showScholarship(Activity owner, String id) { new CommentsBottomSheet(owner, null, id, () -> {}); }
    private CommentsBottomSheet(Activity owner, CommunityPost post, String scholarshipId, Runnable changed) {
        this.owner = owner; this.post = post; this.scholarshipId = scholarshipId; this.changed = changed;
        dialog = new BottomSheetDialog(owner);
        View view = owner.getLayoutInflater().inflate(R.layout.bottom_sheet_comments, null);
        dialog.setContentView(view);
        title = view.findViewById(R.id.tv_comments_title);
        input = view.findViewById(R.id.et_comment_input);
        send = view.findViewById(R.id.btn_send_comment);
        list = view.findViewById(R.id.recycler_comments);
        replyIndicator = view.findViewById(R.id.layout_reply_indicator);
        replyTargetText = view.findViewById(R.id.tv_reply_target_text);
        View btnCancelReply = view.findViewById(R.id.btn_cancel_reply);

        if (btnCancelReply != null) {
            btnCancelReply.setOnClickListener(v -> {
                replyToUser = null;
                if (replyIndicator != null) replyIndicator.setVisibility(View.GONE);
                if (input != null) input.setHint("Viết bình luận...");
            });
        }

        list.setLayoutManager(new LinearLayoutManager(owner)); list.setAdapter(adapter);
        RemoteImage.show(view.findViewById(R.id.iv_user_comment_avatar), ProfileStore.prefs(owner).getString("avatar", ""));
        View btnClose = view.findViewById(R.id.btn_close_comments_sheet);
        if (btnClose != null) btnClose.setOnClickListener(v -> dialog.dismiss());
        title.setOnClickListener(v -> load(page < pages ? page + 1 : 1));
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            public void onScrolled(RecyclerView view, int dx, int dy) {
                if (dy > 0 && !view.canScrollVertically(1) && page < pages) load(page + 1);
            }
        });
        send.setOnClickListener(v -> {
            if (!ApiUi.requireLogin(owner)) return;
            String text = input.getText().toString().trim();
            if (text.isEmpty() || text.length() > 3000) { input.setError("Bình luận cần 1–3000 ký tự."); return; }
            
            if (replyToUser != null && !replyToUser.isEmpty()) {
                text = "Trả lời @" + replyToUser + ": " + text;
            }

            final String sendText = text;
            send.setEnabled(false);
            ApiUi.request(owner, (scholarshipId == null ? ApiClient.getApiService().addComment(ApiUi.bearer(owner), post.getId(), MobileForms.body("content", sendText)) : ApiClient.getApiService().addScholarshipComment(ApiUi.bearer(owner), scholarshipId, MobileForms.body("content", sendText))),
                response -> { 
                    send.setEnabled(true); 
                    if (input.getText().toString().trim().equals(sendText) || input.getText().toString().trim().endsWith(sendText)) input.setText(""); 
                    replyToUser = null;
                    if (replyIndicator != null) replyIndicator.setVisibility(View.GONE);
                    if (input != null) input.setHint("Viết bình luận...");
                    load(1); 
                },
                message -> { send.setEnabled(true); ApiUi.error(owner, message); });
        });
        dialog.show(); load(1);
    }
    private void load(int next) {
        if (loading || !dialog.isShowing()) return;
        loading = true; send.setEnabled(false); title.setText("Đang tải bình luận…");
        ApiUi.request(owner, (scholarshipId == null ? ApiClient.getApiService().getComments(post.getId(), next, 50) : ApiClient.getApiService().scholarshipComments(scholarshipId, next, 50)), result -> {
            loading = false; send.setEnabled(true);
            if (!dialog.isShowing()) return;
            if (next == 1) items.clear();
            if (result.getData() != null) items.addAll(result.getData());
            page = next; pages = result.getTotalPages() == null ? page : result.getTotalPages();
            adapter.notifyDataSetChanged();
            Integer count = result.getCommentCount() == null ? result.getTotal() : result.getCommentCount();
            if (post != null && count != null) { post.setCommentCount(count); changed.run(); }
            title.setOnClickListener(v -> load(page < pages ? page + 1 : 1));
            title.setText("Bình luận (" + (count == null ? items.size() : count) + ")" + (page < pages ? " · Tải thêm" : ""));
        }, message -> { loading = false; send.setEnabled(true); title.setText(message + " · Chạm để thử lại"); title.setOnClickListener(v -> load(next)); });
    }
}
