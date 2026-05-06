package com.example.ministore.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.ministore.R;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.data.repository.AuthRepository;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.EmailService;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class ResetPasswordActivity extends BaseActivity {
    
    private TextInputEditText etEmailOrUsername;
    private Button btnSendResetLink;
    private TextView tvBackToLogin;
    
    private FirebaseRepository firebaseRepository;
    private EmailService emailService;
    
    @Override
    protected void setupUI() {
        setContentView(R.layout.activity_reset_password);
        
        initViews();
        setupClickListeners();
        
        firebaseRepository = FirebaseRepository.getInstance();
        emailService = new EmailService();
    }
    
    private void initViews() {
        etEmailOrUsername = findViewById(R.id.et_email_or_username);
        btnSendResetLink = findViewById(R.id.btn_send_reset_link);
        tvBackToLogin = findViewById(R.id.tv_back_to_login);
    }
    
    private void setupClickListeners() {
        btnSendResetLink.setOnClickListener(v -> sendResetLink());
        tvBackToLogin.setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }
    
    private void sendResetLink() {
        String emailOrUsername = etEmailOrUsername.getText().toString().trim();
        if (emailOrUsername.isEmpty()) {
            etEmailOrUsername.setError("Vui lòng nhập email hoặc tên đăng nhập");
            etEmailOrUsername.requestFocus();
            return;
        }
        btnSendResetLink.setEnabled(false);
        btnSendResetLink.setText("Đang xử lý...");
        findUserAndSendResetLink(emailOrUsername);
    }
    
    private void findUserAndSendResetLink(String emailOrUsername) {
        firebaseRepository.getUserByEmail(emailOrUsername, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount user) {
                if (user != null) {
                    createAndSendResetToken(user);
                } else {
                    firebaseRepository.getUserByUsername(emailOrUsername, new FirebaseRepository.UserCallback() {
                        @Override
                        public void onSuccess(UserAccount user) {
                            if (user != null) {
                                createAndSendResetToken(user);
                            } else {
                                btnSendResetLink.setEnabled(true);
                                btnSendResetLink.setText("Gửi link đặt lại mật khẩu");
                                showToast("Không tìm thấy tài khoản với email/tên đăng nhập này");
                            }
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            btnSendResetLink.setEnabled(true);
                            btnSendResetLink.setText("Gửi link đặt lại mật khẩu");
                            showToast("Lỗi: " + e.getMessage());
                        }
                    });
                }
            }
            
            @Override
            public void onError(Exception e) {
                btnSendResetLink.setEnabled(true);
                btnSendResetLink.setText("Gửi link đặt lại mật khẩu");
                showToast("Lỗi: " + e.getMessage());
            }
        });
    }
    
    private void createAndSendResetToken(UserAccount user) {
        firebaseRepository.createPasswordResetToken(
            user.firebaseDocumentId,
            user.email,
            1,
            new FirebaseRepository.TokenCallback() {
                @Override
                public void onSuccess(com.example.ministore.data.model.PasswordResetToken token) {
                    if (token == null) {
                        btnSendResetLink.setEnabled(true);
                        btnSendResetLink.setText("Gửi link đặt lại mật khẩu");
                        showToast("Lỗi tạo token reset password");
                        return;
                    }
                    String backendBaseUrl = EmailService.getBackendBaseUrl();
                    String resetUrl = backendBaseUrl + "/api/reset-password?token=" + token.token;
                    emailService.sendResetPasswordEmail(
                        user.email,
                        user.username,
                        resetUrl,
                        new Callback() {
                            @Override
                            public void onFailure(Call call, IOException e) {
                                android.util.Log.e("ResetPasswordActivity", "Lỗi gửi email reset password: " + e.getMessage());
                                runOnUiThread(() -> {
                                    btnSendResetLink.setEnabled(true);
                                    btnSendResetLink.setText("Gửi link đặt lại mật khẩu");
                                    showToast("Lỗi gửi email. Vui lòng thử lại sau.");
                                });
                            }
                            
                            @Override
                            public void onResponse(Call call, Response response) throws IOException {
                                android.util.Log.d("ResetPasswordActivity", "Email reset password đã được gửi");
                                runOnUiThread(() -> {
                                    showToast("Đã gửi link đặt lại mật khẩu đến email của bạn. Vui lòng kiểm tra hộp thư.");
                                    new android.os.Handler().postDelayed(() -> {
                                        Intent intent = new Intent(ResetPasswordActivity.this, LoginActivity.class);
                                        startActivity(intent);
                                        finish();
                                    }, 2000);
                                });
                            }
                        }
                    );
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("ResetPasswordActivity", "Lỗi tạo token: " + e.getMessage());
                    btnSendResetLink.setEnabled(true);
                    btnSendResetLink.setText("Gửi link đặt lại mật khẩu");
                    showToast("Lỗi: " + e.getMessage());
                }
            }
        );
    }
}

