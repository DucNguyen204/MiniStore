package com.example.ministore.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import com.example.ministore.R;
import com.example.ministore.data.model.Role;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.repository.AuthRepository;
import com.example.ministore.ui.admin.AdminMainActivity;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.ui.customer.MainActivity;
import com.example.ministore.utils.Result;
import com.example.ministore.utils.Validators;
import com.example.ministore.utils.CartManager;
import com.example.ministore.utils.CartFirebaseHelper;
import com.example.ministore.data.model.OrderItem;
import java.util.List;

public class LoginActivity extends BaseActivity {
    
    private EditText etUsername;
    private EditText etPassword;
    private Button btnLogin;
    private Button btnRegister;
    private android.widget.TextView tvForgotPassword;
    
    private AuthRepository authRepository;
    
    @Override
    protected void setupUI() {
        setContentView(R.layout.activity_login);
        
        initViews();
        setupClickListeners();
        authRepository = new AuthRepository(this);
    }
    
    private void initViews() {
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        btnRegister = findViewById(R.id.btn_register);
        tvForgotPassword = findViewById(R.id.tv_forgot_password);
    }
    
    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> performLogin());
        btnRegister.setOnClickListener(v -> navigateToRegister());
        tvForgotPassword.setOnClickListener(v -> navigateToResetPassword());
    }
    
    private void navigateToResetPassword() {
        Intent intent = new Intent(this, ResetPasswordActivity.class);
        startActivity(intent);
    }
    
    private void navigateToRegister() {
        Intent intent = new Intent(this, RegisterActivity.class);
        startActivity(intent);
    }
    
    private void performLogin() {
        try {
            String username = Validators.cleanString(etUsername.getText().toString());
            String password = etPassword.getText().toString();
            
            android.util.Log.d("LoginActivity", "Login attempt - Username: '" + username + "', Password: '" + password + "'");
            if (username.isEmpty()) {
                etUsername.setError("Vui lòng nhập tên đăng nhập");
                etUsername.requestFocus();
                return;
            }
            
            if (!Validators.isValidPassword(password)) {
                etPassword.setError("Mật khẩu phải có ít nhất 6 ký tự");
                etPassword.requestFocus();
                return;
            }
            btnLogin.setEnabled(false);
            btnLogin.setText("Đang đăng nhập...");
            authRepository.login(username, password);
            authRepository.getLoginResult().observe(this, result -> {
                handleLoginResult(result);
            });
        } catch (Exception e) {
            e.printStackTrace();
            btnLogin.setEnabled(true);
            btnLogin.setText("Đăng nhập");
            showToast("Lỗi đăng nhập: " + e.getMessage());
        }
    }
    
    private void handleLoginResult(Result<UserAccount> result) {
        try {
            btnLogin.setEnabled(true);
            btnLogin.setText("Đăng nhập");
            
            if (result.isSuccess()) {
                UserAccount user = result.getData();
                android.util.Log.d("LoginActivity", "Login successful - user.id: " + user.id + ", firebaseDocId: " + user.firebaseDocumentId + ", username: " + user.username);
                sessionManager.createSession(user.id, user.firebaseDocumentId, user.username, user.role);
                android.util.Log.d("LoginActivity", "Session created - userId in session: " + sessionManager.getUserId());
                if (user.role == Role.CUSTOMER && user.firebaseDocumentId != null && !user.firebaseDocumentId.isEmpty()) {
                    loadCartFromFirebase(user.firebaseDocumentId, user.id);
                }
                Intent intent;
                if (user.role == Role.ADMIN) {
                    intent = new Intent(this, AdminMainActivity.class);
                } else {
                    intent = new Intent(this, MainActivity.class);
                }
                
                startActivity(intent);
                finish();
            } else {
                showToast(result.getError());
            }
        } catch (Exception e) {
            e.printStackTrace();
            btnLogin.setEnabled(true);
            btnLogin.setText("Đăng nhập");
            showToast("Lỗi xử lý đăng nhập: " + e.getMessage());
        }
    }

    
    private void loadCartFromFirebase(String userFirebaseDocumentId, int userId) {
        CartFirebaseHelper cartFirebaseHelper = new CartFirebaseHelper();
        cartFirebaseHelper.loadCartFromFirebase(userFirebaseDocumentId, new CartFirebaseHelper.CartItemsCallback() {
            @Override
            public void onSuccess(List<OrderItem> items) {
                android.util.Log.d("LoginActivity", "Loaded " + items.size() + " items from Firebase cart");
                CartManager cartManager = CartManager.getInstance(LoginActivity.this);
                cartManager.initializeForUser(userId);
                cartManager.replaceCartItems(items);
                android.util.Log.d("LoginActivity", "Cart synced from Firebase to local storage: " + items.size() + " items");
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("LoginActivity", "Error loading cart from Firebase: " + e.getMessage());
            }
        });
    }
}
