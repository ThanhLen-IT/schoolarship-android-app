package com.example.myapplication;

import java.io.Serializable;

public class CommentItem implements Serializable {
    private String id;
    private String authorName;
    private String text;
    private String timeAgo;
    private int avatarResId;

    public CommentItem(String id, String authorName, String text, String timeAgo, int avatarResId) {
        this.id = id;
        this.authorName = authorName;
        this.text = text;
        this.timeAgo = timeAgo;
        this.avatarResId = avatarResId;
    }

    public String getId() { return id; }
    public String getAuthorName() { return authorName; }
    public String getText() { return text; }
    public String getTimeAgo() { return timeAgo; }
    public int getAvatarResId() { return avatarResId; }
}
