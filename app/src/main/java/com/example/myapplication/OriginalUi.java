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
        if (layout == R.layout.activity_personal_profile) clearProfileSamples(a);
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
        clearProfileSamples(a);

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
                R.id.tv_experience_role,
                u.getExperienceRole());
        OriginalListScreen.text(a.findViewById(R.id.main), R.id.tv_experience_org, u.getExperienceOrganization());
        ProfileScholarshipTags.load((androidx.appcompat.app.AppCompatActivity)a, u.getId(), u.isVerifiedMentor());
        RemoteImage.show(a.findViewById(R.id.iv_profile_avatar), u.getAvatarUrl());
        a.findViewById(R.id.iv_profile_verified)
                .setVisibility(u.isVerifiedMentor() ? View.VISIBLE : View.GONE);
    }

    // Keep the design's views; never show sample biography, social counts or education as live data.
    static void clearProfileSamples(Activity a) {
        View root = a.findViewById(R.id.main);
        for (int resource : new int[] {R.string.education_date_default, R.string.education_level_default,
                R.string.experience_org_default, R.string.experience_date_default,
                R.string.stat_followers, R.string.stat_posts, R.string.stat_connections})
            replaceText(root, a.getString(resource), "Chưa có dữ liệu");
        ((TextView) a.findViewById(R.id.tv_mentor_average_rating)).setText("Chưa có đánh giá");
        ((TextView) a.findViewById(R.id.tv_mentor_review_count)).setText("(0 đánh giá)");
        ((TextView) a.findViewById(R.id.tv_profile_name)).setText("Đang tải hồ sơ…");
        for (int id : new int[] {R.id.tv_profile_bio, R.id.tv_profile_student_status,
                R.id.tv_education_school, R.id.tv_education_major, R.id.tv_experience_role, R.id.tv_experience_org})
            ((TextView) a.findViewById(id)).setText("");
        RemoteImage.show(a.findViewById(R.id.iv_profile_avatar), null);
        a.findViewById(R.id.iv_profile_verified).setVisibility(View.GONE);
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
