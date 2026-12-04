package com.example.myapplication;

import android.graphics.Color;
import android.graphics.PorterDuff;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class CommunityPostAdapter extends RecyclerView.Adapter<CommunityPostAdapter.ViewHolder> {

    private final List<CommunityPost> postList;
    private Runnable reload;

    public CommunityPostAdapter(List<CommunityPost> postList) {
        this.postList = postList;
    }

    public CommunityPostAdapter(List<CommunityPost> posts, Runnable reload) {
        this(posts);
        this.reload = reload;
    }

    private android.app.Activity activity(android.content.Context context) {
        while (context instanceof android.content.ContextWrapper
                && !(context instanceof android.app.Activity))
            context = ((android.content.ContextWrapper) context).getBaseContext();
        return (android.app.Activity) context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view =
                LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_community_post, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CommunityPost post = postList.get(position);

        RemoteImage.show(holder.ivAvatar, post.getAvatarUrl());
        holder.tvAuthorName.setText(post.getAuthorName());
        holder.tvPostTime.setText(post.getTimeAgo());
        MentionText.bind(holder.tvContent, post);

        if (post.isVerified()) {
            holder.ivVerificationBadge.setVisibility(View.VISIBLE);
        } else {
            holder.ivVerificationBadge.setVisibility(View.GONE);
        }

        holder.ivMedia.setVisibility(
                post.getImageUrl() == null || post.getImageUrl().isEmpty()
                        ? View.GONE
                        : View.VISIBLE);
        RemoteImage.show(holder.ivMedia, post.getImageUrl());
        holder.tvLikeCount.setText(String.valueOf(post.getLikeCount()));
        holder.tvCommentCount.setText(String.valueOf(post.getCommentCount()));
        holder.tvShareCount.setText(String.valueOf(post.getShareCount()));

        updateLikeIconState(holder, post.isLiked());
        updateSaveIconState(holder, post.isSaved());

        holder.btnBookmark.setEnabled(true);
        holder.btnLike.setOnClickListener(
                v -> {
                    android.app.Activity owner = activity(v.getContext());
                    if (!ApiUi.requireLogin(owner)) return;
                    holder.btnLike.setEnabled(false);
                    ApiUi.request(
                            owner,
                            ApiClient.getApiService().likePost(ApiUi.bearer(owner), post.getId()),
                            result -> {
                                holder.btnLike.setEnabled(true);
                                if (result.getLiked() != null) post.setLiked(result.getLiked());
                                if (result.getLikeCount() != null)
                                    post.setLikeCount(result.getLikeCount());
                                notifyDataSetChanged();
                            },
                            message -> {
                                holder.btnLike.setEnabled(true);
                                ApiUi.error(owner, message);
                            });
                });
        holder.btnComment.setOnClickListener(v -> CommentsBottomSheet.show(activity(v.getContext()), post, () -> notifyDataSetChanged()));
        holder.btnShare.setOnClickListener(v -> ShareBottomSheet.show(activity(v.getContext()), post));
        holder.tvShareCount.setVisibility(View.GONE);
        holder.btnBookmark.setVisibility(View.VISIBLE);
        holder.btnBookmark.setContentDescription(post.isSaved() ? "Bỏ lưu bài viết" : "Lưu bài viết");
        holder.btnBookmark.setOnClickListener(v -> {
            android.app.Activity owner = activity(v.getContext());
            if (!ApiUi.requireLogin(owner)) return;
            boolean next = !post.isSaved();
            holder.btnBookmark.setEnabled(false);
            ApiUi.request(owner, next
                ? ApiClient.getApiService().bookmarkPost(ApiUi.bearer(owner), post.getId())
                : ApiClient.getApiService().unbookmarkPost(ApiUi.bearer(owner), post.getId()), result -> {
                    holder.btnBookmark.setEnabled(true); post.setSaved(next); notifyDataSetChanged();
                }, message -> { holder.btnBookmark.setEnabled(true); ApiUi.error(owner, message); });
        });
        holder.layoutConnectMentor.setVisibility(View.GONE);
        holder.btnMenu.setVisibility(View.GONE);
    }

    private void updateLikeIconState(ViewHolder holder, boolean isLiked) {
        if (isLiked) {
            holder.ivLikeIcon.setColorFilter(Color.parseColor("#EF4444"), PorterDuff.Mode.SRC_IN);
        } else {
            holder.ivLikeIcon.clearColorFilter();
        }
    }

    private void updateSaveIconState(ViewHolder holder, boolean isSaved) {
        if (isSaved) {
            holder.btnBookmark.setColorFilter(Color.parseColor("#0F0954"), PorterDuff.Mode.SRC_IN);
        } else {
            holder.btnBookmark.clearColorFilter();
        }
    }

    @Override
    public int getItemCount() {
        return postList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAvatar,
                ivVerificationBadge,
                ivMedia,
                ivLikeIcon,
                ivCommentIcon,
                ivShareIcon,
                btnBookmark;
        TextView tvAuthorName, tvPostTime, tvContent, tvLikeCount, tvCommentCount, tvShareCount;
        View btnLike, btnComment, btnShare, layoutConnectMentor;
        ImageButton btnMenu;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_author_avatar);
            ivVerificationBadge = itemView.findViewById(R.id.iv_verification_badge);
            tvAuthorName = itemView.findViewById(R.id.tv_author_name);
            tvPostTime = itemView.findViewById(R.id.tv_post_time);
            btnMenu = itemView.findViewById(R.id.btn_post_menu);
            tvContent = itemView.findViewById(R.id.tv_post_content);
            ivMedia = itemView.findViewById(R.id.iv_post_media);
            layoutConnectMentor = itemView.findViewById(R.id.layout_connect_mentor);
            btnLike = itemView.findViewById(R.id.btn_like);
            btnComment = itemView.findViewById(R.id.btn_comment);
            btnShare = itemView.findViewById(R.id.btn_share);
            ivLikeIcon = itemView.findViewById(R.id.iv_like_icon);
            ivCommentIcon = itemView.findViewById(R.id.iv_comment_icon);
            ivShareIcon = itemView.findViewById(R.id.iv_share_icon);
            tvLikeCount = itemView.findViewById(R.id.tv_like_count);
            tvCommentCount = itemView.findViewById(R.id.tv_comment_count);
            tvShareCount = itemView.findViewById(R.id.tv_share_count);
            btnBookmark = itemView.findViewById(R.id.btn_bookmark);
        }
    }
}
