package com.example.myapplication;

import android.app.Activity;
import android.content.*;
import android.view.View;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetDialog;

final class ShareBottomSheet {
    static void show(Activity owner, CommunityPost post) {
        BottomSheetDialog dialog = new BottomSheetDialog(owner);
        View view = owner.getLayoutInflater().inflate(R.layout.bottom_sheet_share, null);
        dialog.setContentView(view);
        // Use the deployed domain; never claim that a locally fabricated share was posted externally.
        String link = "https://scholarship-uit.duckdns.org/api/posts/" + post.getId();
        ((TextView) view.findViewById(R.id.tv_share_link)).setText(link);
        View.OnClickListener copy = v -> {
            ((ClipboardManager) owner.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Bài viết", link));
            android.widget.Toast.makeText(owner, "Đã sao chép liên kết", android.widget.Toast.LENGTH_SHORT).show();
        };
        view.findViewById(R.id.btn_share_copy_link).setOnClickListener(copy);
        view.findViewById(R.id.btn_copy_link_action).setOnClickListener(copy);
        View.OnClickListener share = v -> owner.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, post.getContent() + "\n" + link), "Chia sẻ bài viết"));
        view.findViewById(R.id.btn_share_more).setOnClickListener(share);
        view.findViewById(R.id.btn_share_facebook).setOnClickListener(share);
        view.findViewById(R.id.btn_share_in_app).setOnClickListener(v -> {
            ((ClipboardManager) owner.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Bài viết", link));
            owner.startActivity(new Intent(owner, MessagesActivity.class));
            android.widget.Toast.makeText(owner, "Đã sao chép liên kết; chọn hội thoại để dán và gửi.", android.widget.Toast.LENGTH_LONG).show();
        });
        view.findViewById(R.id.btn_close_share_sheet).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }
}
