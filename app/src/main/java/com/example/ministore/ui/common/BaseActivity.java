package com.example.ministore.ui.common;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ministore.utils.SessionManager;

public abstract class BaseActivity extends AppCompatActivity {
    
    protected SessionManager sessionManager;
    
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        setupUI();
        setupObservers();
    }
    
    protected abstract void setupUI();
    
    protected void setupObservers() {
    }
    
    protected void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
    
    protected void showLongToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    
    protected boolean isLoggedIn() {
        return sessionManager.isLoggedIn();
    }
    
    protected int getCurrentUserId() {
        return sessionManager.getUserId();
    }
    
    protected String getCurrentUsername() {
        return sessionManager.getUsername();
    }
    
    protected String getCurrentUserFirebaseDocId() {
        return sessionManager.getFirebaseDocId();
    }
}
