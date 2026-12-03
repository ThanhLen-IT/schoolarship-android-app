package com.example.myapplication;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.ViewHolder> {

    private final List<CommentItem> commentList;

    public CommentAdapter(List<CommentItem> commentList) {
        this.commentList = commentList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment_row, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CommentItem item = commentList.get(position);

        holder.ivAvatar.setImageResource(item.getAvatarResId());
        holder.tvAuthor.setText(item.getAuthorName());
        holder.tvText.setText(item.getText());
        holder.tvTime.setText(item.getTimeAgo());

        // Click avatar or name -> open visitor profile
        View.OnClickListener profileListener = v -> {
            Intent intent = new Intent(v.getContext(), PersonalProfileActivity.class);
            intent.putExtra(PersonalProfileActivity.EXTRA_IS_SELF_PROFILE, false);
            v.getContext().startActivity(intent);
        };
        holder.ivAvatar.setOnClickListener(profileListener);
        holder.tvAuthor.setOnClickListener(profileListener);
    }

    @Override
    public int getItemCount() {
        return commentList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAvatar;
        TextView tvAuthor, tvText, tvTime;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_comment_avatar);
            tvAuthor = itemView.findViewById(R.id.tv_comment_author);
            tvText = itemView.findViewById(R.id.tv_comment_text);
            tvTime = itemView.findViewById(R.id.tv_comment_time);
        }
    }
}
