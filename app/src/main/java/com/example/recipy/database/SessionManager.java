package com.example.recipy.database;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "recipe_finder_session";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_NAME = "user_name";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(String email, String name) {
        prefs.edit()
                .putString(KEY_EMAIL, email == null ? "" : email.trim().toLowerCase())
                .putString(KEY_NAME, name == null ? "" : name)
                .apply();
    }

    public boolean isLoggedIn() {
        return !getEmail().isEmpty();
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getName() {
        return prefs.getString(KEY_NAME, "");
    }

    public String getInitials() {
        String name = getName().trim();
        if (name.isEmpty()) return "RF";
        String[] parts = name.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length && sb.length() < 2; i++) {
            sb.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        return sb.toString();
    }

    public void logout() {
        prefs.edit().clear().apply();
    }
}