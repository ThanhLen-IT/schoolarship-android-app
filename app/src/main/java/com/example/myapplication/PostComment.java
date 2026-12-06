package com.example.myapplication;

import java.io.Serializable;

public class PostComment implements Serializable {
    public String id;
    public String content;
    public String user_name;
    public String created_at;
    public String user_avatar;
    public String reply_to_name;

    public PostComment() {}

    public PostComment(String id, String user_name, String content, String created_at, String user_avatar) {
        this.id = id;
        this.user_name = user_name;
        this.content = content;
        this.created_at = created_at;
        this.user_avatar = user_avatar;
    }

    public PostComment(String id, String user_name, String content, String created_at, String user_avatar, String reply_to_name) {
        this.id = id;
        this.user_name = user_name;
        this.content = content;
        this.created_at = created_at;
        this.user_avatar = user_avatar;
        this.reply_to_name = reply_to_name;
    }
}
