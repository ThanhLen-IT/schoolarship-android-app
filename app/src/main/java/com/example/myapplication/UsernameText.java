package com.example.myapplication;

import java.util.Locale;

final class UsernameText {
    private UsernameText() {}
    static String normalize(String value) {
        if (value == null) return "";
        String text = value.trim();
        return (text.startsWith("@") ? text.substring(1) : text).toLowerCase(Locale.ROOT);
    }
    static boolean valid(String value) { return normalize(value).matches("[a-z0-9_]{3,30}"); }
    static String display(String value) {
        String normalized = normalize(value);
        return normalized.isEmpty() ? "" : "@" + normalized;
    }
    static String name(String name, String username) {
        String handle = display(username);
        return (name == null ? "" : name) + (handle.isEmpty() ? "" : "\n" + handle);
    }
}
