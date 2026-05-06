package com.example.ministore.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.ministore.R;
import com.example.ministore.data.model.PasswordResetToken;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.Validators;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class NewPasswordActivity extends BaseActivity {
    
    private TextInputEditText etNewPassword;
    private TextInputEditText etConfirmPassword;
    private Button btnResetPassword;
    private TextView tvError;
    
    private FirebaseRepository firebaseRepository;
    private String token;
    private PasswordResetToken resetToken;
    
    @Override
    protected void setupUI() {
        Intent intent = getIntent();
        token = intent.getStringExtra("token");
        if (token == null || token.isEmpty()) {
            android.net.Uri data = intent.getData();
            if (data != null) {
                token = data.getQueryParameter("token");
            }
        }
        
        if (token == null || token.isEmpty()) {
            showToast("Link không hợp lệ");
            finish();
            return;
        }
        
        setContentView(R.layout.activity_new_password);
        
        initViews();
        setupClickListeners();
        firebaseRepository = FirebaseRepository.getInstance();
        verifyToken();
    }
    
    private void initViews() {
        etNewPassword = findViewById(R.id.et_new_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        btnResetPassword = findViewById(R.id.btn_reset_password);
        tvError = findViewById(R.id.tv_error);
    }
    
    private void setupClickListeners() {
        btnResetPassword.setOnClickListener(v -> resetPassword());
    }
    
    private void verifyToken() {
        btnResetPassword.setEnabled(false);
        btnResetPassword.setText("Đang xác thực...");
        
        firebaseRepository.verifyPasswordResetToken(token, new FirebaseRepository.TokenCallback() {
            @Override
            public void onSuccess(PasswordResetToken token) {
                if (token == null || !token.isValid()) {
                    runOnUiThread(() -> {
                        tvError.setText("Link đặt lại mật khẩu không hợp lệ hoặc đã hết hạn. Vui lòng yêu cầu link mới.");
                        tvError.setVisibility(android.view.View.VISIBLE);
                        btnResetPassword.setEnabled(false);
                        btnResetPassword.setText("Link không hợp lệ");
                    });
                    return;
                }
                
                resetToken = token;
                runOnUiThread(() -> {
                    tvError.setVisibility(android.view.View.GONE);
                    btnResetPassword.setEnabled(true);
                    btnResetPassword.setText("Đặt lại mật khẩu");
                });
            }
            
            @Override
            public void onError(Exception e) {
                runOnUiThread(() -> {
                    tvError.setText("Lỗi xác thực link: " + e.getMessage());
                    tvError.setVisibility(android.view.View.VISIBLE);
                    btnResetPassword.setEnabled(false);
                    btnResetPassword.setText("Lỗi xác thực");
                });
            }
        });
    }
    
    private void resetPassword() {
        String newPassword = etNewPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();
        if (newPassword.isEmpty()) {
            etNewPassword.setError("Vui lòng nhập mật khẩu mới");
            etNewPassword.requestFocus();
            return;
        }
        
        if (!Validators.isValidPassword(newPassword)) {
            etNewPassword.setError("Mật khẩu phải có ít nhất 6 ký tự");
            etNewPassword.requestFocus();
            return;
        }
        
        if (!newPassword.equals(confirmPassword)) {
            etConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            etConfirmPassword.requestFocus();
            return;
        }
        btnResetPassword.setEnabled(false);
        btnResetPassword.setText("Đang xử lý...");
        firebaseRepository.updatePasswordByToken(token, newPassword, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    showToast("Đặt lại mật khẩu thành công! Vui lòng đăng nhập lại.");
                    new android.os.Handler().postDelayed(() -> {
                        Intent intent = new Intent(NewPasswordActivity.this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }, 1000);
                });
            }
            
            @Override
            public void onError(Exception e) {
                runOnUiThread(() -> {
                    btnResetPassword.setEnabled(true);
                    btnResetPassword.setText("Đặt lại mật khẩu");
                    showToast("Lỗi đặt lại mật khẩu: " + e.getMessage());
                });
            }
        });
    }
}

