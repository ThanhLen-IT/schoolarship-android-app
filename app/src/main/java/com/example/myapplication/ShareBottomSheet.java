package com.example.myapplication;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class ShareBottomSheet extends BottomSheetDialogFragment {

    private CommunityPost post;

    public static ShareBottomSheet newInstance(CommunityPost post) {
        ShareBottomSheet fragment = new ShareBottomSheet();
        fragment.post = post;
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_share, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ImageView btnClose = view.findViewById(R.id.btn_close_share_sheet);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> dismiss());
        }

        TextView tvShareLink = view.findViewById(R.id.tv_share_link);
        if (tvShareLink != null && post != null) {
            tvShareLink.setText("https://globalsuccess.app/post/" + post.getId());
        }

        // Copy Link Action
        View btnShareCopyLink = view.findViewById(R.id.btn_share_copy_link);
        Button btnCopyLinkAction = view.findViewById(R.id.btn_copy_link_action);

        View.OnClickListener copyListener = v -> {
            String link = tvShareLink != null ? tvShareLink.getText().toString() : "https://globalsuccess.app/post/102938";
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                ClipData clip = ClipData.newPlainText("Post Link", link);
                clipboard.setPrimaryClip(clip);
            }
            Toast.makeText(getContext(), "Đã sao chép liên kết bài viết!", Toast.LENGTH_SHORT).show();
            dismiss();
        };

        if (btnShareCopyLink != null) btnShareCopyLink.setOnClickListener(copyListener);
        if (btnCopyLinkAction != null) btnCopyLinkAction.setOnClickListener(copyListener);

        // Share in App
        View btnShareInApp = view.findViewById(R.id.btn_share_in_app);
        if (btnShareInApp != null) {
            btnShareInApp.setOnClickListener(v -> {
                Intent intent = new Intent(getContext(), MessagesActivity.class);
                startActivity(intent);
                dismiss();
            });
        }

        // Share Facebook
        View btnShareFacebook = view.findViewById(R.id.btn_share_facebook);
        if (btnShareFacebook != null) {
            btnShareFacebook.setOnClickListener(v -> {
                Toast.makeText(getContext(), "Đã chia sẻ lên Facebook!", Toast.LENGTH_SHORT).show();
                dismiss();
            });
        }

        // Share System More
        View btnShareMore = view.findViewById(R.id.btn_share_more);
        if (btnShareMore != null) {
            btnShareMore.setOnClickListener(v -> {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Chia sẻ bài viết từ Global Success");
                shareIntent.putExtra(Intent.EXTRA_TEXT, (post != null ? post.getContent() + "\n" : "") + "https://globalsuccess.app/post/" + (post != null ? post.getId() : "102938"));
                startActivity(Intent.createChooser(shareIntent, "Chia sẻ bài viết qua"));
                dismiss();
            });
        }
    }
}
