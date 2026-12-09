package com.example.myapplication;

import android.content.Context;

final class ProfileStore {
    private ProfileStore() {}

    static android.content.SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(
                "profile_" + new TokenManager(context).getUserEmail(), Context.MODE_PRIVATE);
    }

    static String name(Context context) {
        return UsernameText.name(
                prefs(context).getString("name", new TokenManager(context).getUserName()),
                prefs(context).getString("username", ""));
    }

    static void save(Context context, UserProfile profile) {
        prefs(context)
                .edit()
                .putInt("followers", profile.hasSocialCounts() ? profile.getFollowerCount() : prefs(context).getInt("followers", 0))
                .putInt("following", profile.hasSocialCounts() ? profile.getFollowingCount() : prefs(context).getInt("following", 0))
                .putInt("posts", profile.hasSocialCounts() ? profile.getPostCount() : prefs(context).getInt("posts", 0))
                .putString("id", text(profile.getId()))
                .putString("phone", text(profile.getPhone()))
                .putString("birth_date", text(profile.getBirthDate()))
                .putString("experience_role", text(profile.getExperienceRole()))
                .putString("experience_organization", text(profile.getExperienceOrganization()))
                .putString("name", text(profile.getFullName()))
                .putString("username", text(profile.getUsername()))
                .putString("university", text(profile.getUniversity()))
                .putString("major", text(profile.getMajor()))
                .putString("bio", text(profile.getBio()))
                .putString(
                        "skills",
                        profile.getSkills() == null
                                ? ""
                                : TextJoiner.join(", ", profile.getSkills()))
                .putBoolean("verified_mentor", profile.isVerifiedMentor())
                .putString("avatar", text(profile.getAvatarUrl()))
                .apply();
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}
