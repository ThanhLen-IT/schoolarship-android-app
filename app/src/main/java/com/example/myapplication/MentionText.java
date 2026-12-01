package com.example.myapplication;

import android.content.Intent;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.TextView;

final class MentionText {
    static void bind(TextView view, CommunityPost post) {
        SpannableString text = new SpannableString(post.getContent());
        if (post.getMentions() != null) for (PostMention mention : post.getMentions()) {
            String source = "title".equals(mention.field) ? post.getTitle() : post.getRawContent();
            if (mention.user_id == null || mention.start_index < 0 || mention.end_index > source.length()
                    || mention.end_index <= mention.start_index) continue;
            if (!source.substring(mention.start_index, mention.end_index).equalsIgnoreCase("@" + mention.username)) continue;
            int offset = "title".equals(mention.field) ? 0 : post.getTitle().isEmpty() ? 0 : post.getTitle().length() + 2;
            int start = offset + mention.start_index, end = offset + mention.end_index;
            if (end > text.length()) continue;
            text.setSpan(new ClickableSpan() {
                @Override public void onClick(View clicked) {
                    clicked.getContext().startActivity(new Intent(clicked.getContext(), PublicProfileActivity.class)
                            .putExtra("user_id", mention.user_id));
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        view.setText(text);
        view.setMovementMethod(LinkMovementMethod.getInstance());
    }
}
