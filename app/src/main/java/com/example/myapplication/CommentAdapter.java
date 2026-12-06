package com.example.myapplication;

import android.content.Intent;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.ViewHolder> {

    public interface OnReplyClickListener {
        void onReplyClick(PostComment comment, int position);
    }

    private final List<PostComment> commentList;
    private final OnReplyClickListener replyClickListener;

    public CommentAdapter(List<PostComment> commentList, OnReplyClickListener replyClickListener) {
        this.commentList = commentList;
        this.replyClickListener = replyClickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment_row, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PostComment item = commentList.get(position);

        if ("avata_nam".equals(item.user_avatar)) {
            holder.ivAvatar.setImageResource(R.drawable.avata_nam);
        } else {
            holder.ivAvatar.setImageResource(R.drawable.avata_nu);
        }
        holder.tvAuthor.setText(item.user_name);

        if (!TextUtils.isEmpty(item.reply_to_name)) {
            holder.tvText.setText("Trả lời @" + item.reply_to_name + ": " + item.content);
        } else {
            holder.tvText.setText(item.content);
        }

        holder.tvTime.setText(item.created_at);

        // Click avatar or name -> open profile
        View.OnClickListener profileListener = v -> {
            Intent intent = new Intent(v.getContext(), PersonalProfileActivity.class);
            v.getContext().startActivity(intent);
        };
        holder.ivAvatar.setOnClickListener(profileListener);
        holder.tvAuthor.setOnClickListener(profileListener);

        // Click Reply -> Trigger reply listener
        if (holder.btnReply != null) {
            holder.btnReply.setOnClickListener(v -> {
                if (replyClickListener != null) {
                    int pos = holder.getBindingAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        replyClickListener.onReplyClick(item, pos);
                    }
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return commentList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAvatar;
        TextView tvAuthor, tvText, tvTime, btnReply;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_comment_avatar);
            tvAuthor = itemView.findViewById(R.id.tv_comment_author);
            tvText = itemView.findViewById(R.id.tv_comment_text);
            tvTime = itemView.findViewById(R.id.tv_comment_time);
            btnReply = itemView.findViewById(R.id.btn_reply_comment);
        }
    }
}
