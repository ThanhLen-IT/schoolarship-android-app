package com.example.myapplication;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;

public class CommentsBottomSheet extends BottomSheetDialogFragment {

    private List<CommentItem> commentList;
    private CommentAdapter adapter;
    private TextView tvCommentsTitle;
    private CommunityPost post;

    public static CommentsBottomSheet newInstance(CommunityPost post) {
        CommentsBottomSheet fragment = new CommentsBottomSheet();
        fragment.post = post;
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_comments, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ImageView btnClose = view.findViewById(R.id.btn_close_comments_sheet);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> dismiss());
        }

        tvCommentsTitle = view.findViewById(R.id.tv_comments_title);
        RecyclerView recyclerView = view.findViewById(R.id.recycler_comments);
        EditText etCommentInput = view.findViewById(R.id.et_comment_input);
        ImageButton btnSendComment = view.findViewById(R.id.btn_send_comment);

        loadSampleComments();

        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            adapter = new CommentAdapter(commentList);
            recyclerView.setAdapter(adapter);
        }

        updateTitle();

        if (btnSendComment != null) {
            btnSendComment.setOnClickListener(v -> {
                String text = etCommentInput != null ? etCommentInput.getText().toString().trim() : "";
                if (!TextUtils.isEmpty(text)) {
                    CommentItem newComment = new CommentItem(
                            String.valueOf(System.currentTimeMillis()),
                            LocalProfileStore.name(requireContext()),
                            text,
                            "Vừa xong",
                            R.drawable.avata_nam
                    );
                    commentList.add(newComment);
                    if (adapter != null) {
                        adapter.notifyItemInserted(commentList.size() - 1);
                        if (recyclerView != null) {
                            recyclerView.smoothScrollToPosition(commentList.size() - 1);
                        }
                    }
                    if (post != null) {
                        post.setCommentCount(post.getCommentCount() + 1);
                    }
                    if (etCommentInput != null) {
                        etCommentInput.setText("");
                    }
                    updateTitle();
                    Toast.makeText(getContext(), "Đã đăng bình luận!", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void loadSampleComments() {
        commentList = new ArrayList<>();
        commentList.add(new CommentItem("c1", "Nguyễn Văn A", "Bài viết rất hay và chi tiết, cảm ơn bạn đã chia sẻ!", "10 phút trước", R.drawable.avata_nam));
        commentList.add(new CommentItem("c2", "Trần Thị B", "Cho mình hỏi thêm về phần chuẩn bị Motivation Letter với ạ?", "25 phút trước", R.drawable.avata_nu));
        commentList.add(new CommentItem("c3", "Lê Minh C", "Rất hữu ích cho các bạn chuẩn bị nộp hồ sơ đợt tới nè.", "1 giờ trước", R.drawable.avata_nam));
    }

    private void updateTitle() {
        if (tvCommentsTitle != null) {
            tvCommentsTitle.setText("Bình luận (" + commentList.size() + ")");
        }
    }
}
