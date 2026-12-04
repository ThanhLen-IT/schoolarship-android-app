package com.example.myapplication;

import java.io.Serializable;

public class CommunityPost implements Serializable {
    private String id;
    private String moderation_status, moderation_reason;

    public String getModerationStatus() {
        return moderation_status;
    }

    public String getModerationReason() {
        return moderation_reason;
    }

    @com.google.gson.annotations.SerializedName("author_name")
    private String authorName;

    @com.google.gson.annotations.SerializedName("author_avatar")
    private String avatarUrl;

    @com.google.gson.annotations.SerializedName("image_url")
    private String imageUrl;

    @com.google.gson.annotations.SerializedName("author_role")
    private String authorRole;

    private String title;
    private String author_username;
    private java.util.List<PostMention> mentions;

    public String getTitle() {
        return title == null ? "" : title;
    }

    public String getRawContent() {
        return content == null ? "" : content;
    }

    public java.util.List<PostMention> getMentions() {
        return mentions;
    }

    private int avatarResId;

    @com.google.gson.annotations.SerializedName("created_at")
    private String timeAgo;

    private boolean isVerified;
    private String content;
    private int mediaImageResId;

    @com.google.gson.annotations.SerializedName("like_count")
    private int likeCount;

    @com.google.gson.annotations.SerializedName("comment_count")
    private int commentCount;

    private int shareCount;
    @com.google.gson.annotations.SerializedName(value="is_liked", alternate={"isLiked"})
    private boolean isLiked;
    @com.google.gson.annotations.SerializedName(value="is_saved", alternate={"isSaved"})
    private boolean isSaved;

    public CommunityPost(
            String id,
            String authorName,
            int avatarResId,
            String timeAgo,
            boolean isVerified,
            String content,
            int mediaImageResId,
            int likeCount,
            int commentCount,
            int shareCount,
            boolean isLiked,
            boolean isSaved) {
        this.id = id;
        this.authorName = authorName;
        this.avatarResId = avatarResId;
        this.timeAgo = timeAgo;
        this.isVerified = isVerified;
        this.content = content;
        this.mediaImageResId = mediaImageResId;
        this.likeCount = likeCount;
        this.commentCount = commentCount;
        this.shareCount = shareCount;
        this.isLiked = isLiked;
        this.isSaved = isSaved;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getId() {
        return id;
    }

    public String getAuthorName() {
        return UsernameText.name(authorName, author_username);
    }

    public int getAvatarResId() {
        return avatarResId;
    }

    public String getTimeAgo() {
        return timeAgo;
    }

    public boolean isVerified() {
        return "mentor".equals(authorRole);
    }

    public String getContent() {
        return (getTitle().isEmpty() ? "" : getTitle() + "\n\n") + getRawContent();
    }

    public int getMediaImageResId() {
        return mediaImageResId;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public void setCommentCount(int count) { commentCount = count; }

    public int getCommentCount() {
        return commentCount;
    }

    public int getShareCount() {
        return shareCount;
    }

    public boolean isLiked() {
        return isLiked;
    }

    public boolean isSaved() {
        return isSaved;
    }

    public void setLiked(boolean liked) {
        isLiked = liked;
    }

    public void setLikeCount(int likeCount) {
        this.likeCount = likeCount;
    }

    public void setSaved(boolean saved) {
        isSaved = saved;
    }
}
