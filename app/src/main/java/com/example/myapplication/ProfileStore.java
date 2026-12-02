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
