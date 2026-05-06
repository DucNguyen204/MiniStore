package com.example.ministore.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.ministore.data.model.Role;

public class SessionManager {
    
    private static final String PREF_NAME = "MiniStoreSession";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_FIREBASE_DOC_ID = "firebaseDocId";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_USER_ROLE = "userRole";
    private static final String KEY_TOKEN = "token";
    
    private final SharedPreferences preferences;
    private final SharedPreferences.Editor editor;
    
    public SessionManager(Context context) {
        preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = preferences.edit();
    }
    
    public void createSession(int userId, String username, Role role) {
        createSession(userId, null, username, role, null);
    }
    
    public void createSession(int userId, String firebaseDocId, String username, Role role) {
        createSession(userId, firebaseDocId, username, role, null);
    }
    
    public void createSession(int userId, String firebaseDocId, String username, Role role, String token) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putInt(KEY_USER_ID, userId);
        if (firebaseDocId != null) {
            editor.putString(KEY_FIREBASE_DOC_ID, firebaseDocId);
        }
        editor.putString(KEY_USERNAME, username);
        editor.putString(KEY_USER_ROLE, role.name());
        if (token != null) {
            editor.putString(KEY_TOKEN, token);
        }
        editor.apply();
    }
    
    public void clearSession() {
        editor.clear();
        editor.apply();
    }
    
    public boolean isLoggedIn() {
        return preferences.getBoolean(KEY_IS_LOGGED_IN, false);
    }
    
    public int getUserId() {
        return preferences.getInt(KEY_USER_ID, -1);
    }
    
    public String getUsername() {
        return preferences.getString(KEY_USERNAME, null);
    }
    
    public Role getUserRole() {
        String roleString = preferences.getString(KEY_USER_ROLE, null);
        if (roleString != null) {
            try {
                return Role.valueOf(roleString);
            } catch (IllegalArgumentException e) {
                return Role.CUSTOMER;
            }
        }
        return Role.CUSTOMER;
    }
    
    public String getToken() {
        return preferences.getString(KEY_TOKEN, null);
    }
    
    public void updateToken(String token) {
        editor.putString(KEY_TOKEN, token);
        editor.apply();
    }
    
    public void updateUserRole(Role role) {
        editor.putString(KEY_USER_ROLE, role.name());
        editor.apply();
    }
    
    public String getFirebaseDocId() {
        return preferences.getString(KEY_FIREBASE_DOC_ID, null);
    }
}
