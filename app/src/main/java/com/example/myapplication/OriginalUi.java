package com.example.myapplication;

import android.app.Activity;
import android.view.*;
import android.widget.*;

final class OriginalUi {
    static void mount(Activity a, int layout, int backId) {
        a.setContentView(layout);
        View root = a.findViewById(R.id.main);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (v, insets) -> {
                    androidx.core.graphics.Insets b =
                            insets.getInsets(
                                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                                            | androidx.core.view.WindowInsetsCompat.Type.ime());
                    v.setPadding(b.left, b.top, b.right, b.bottom);
                    return insets;
                });
        if (backId != 0) a.findViewById(backId).setOnClickListener(v -> a.finish());
    }

    static void replaceText(View view, CharSequence old, String value) {
        if (view instanceof TextView && ((TextView) view).getText().toString().contentEquals(old))
            ((TextView) view).setText(value);
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                replaceText(((ViewGroup) view).getChildAt(i), old, value);
    }

    static void profile(Activity a, UserProfile u) {
        OriginalListScreen.text(a.findViewById(R.id.main), R.id.tv_profile_name, u.getFullName());
        OriginalListScreen.text(
                a.findViewById(R.id.main),
                R.id.tv_profile_student_status,
                UsernameText.display(u.getUsername()));
        OriginalListScreen.text(a.findViewById(R.id.main), R.id.tv_profile_bio, u.getBio());
        OriginalListScreen.text(
                a.findViewById(R.id.main), R.id.tv_education_school, u.getUniversity());
        OriginalListScreen.text(a.findViewById(R.id.main), R.id.tv_education_major, u.getMajor());
        OriginalListScreen.text(
                a.findViewById(R.id.main),
                R.id.tv_profile_skills,
                u.getSkills() == null ? "" : TextJoiner.join(", ", u.getSkills()));
        RemoteImage.show(a.findViewById(R.id.iv_profile_avatar), u.getAvatarUrl());
        a.findViewById(R.id.iv_profile_verified)
                .setVisibility(u.isVerifiedMentor() ? View.VISIBLE : View.GONE);
    }

    static String date(String raw, String pattern) {
        if (raw == null || raw.isEmpty()) return "";
        for (String source :
                new String[] {"yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ssXXX"}) {
            try {
                java.text.SimpleDateFormat parser =
                        new java.text.SimpleDateFormat(source, java.util.Locale.ROOT);
                parser.setLenient(false);
                java.util.Date value = parser.parse(raw);
                java.text.SimpleDateFormat format =
                        new java.text.SimpleDateFormat(pattern, java.util.Locale.ROOT);
                format.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
                return format.format(value);
            } catch (java.text.ParseException ignored) {
            }
        }
        return raw;
    }
}
