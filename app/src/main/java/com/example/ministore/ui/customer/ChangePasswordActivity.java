package com.example.ministore.ui.customer;

import android.content.Intent;
import android.widget.Button;
import android.widget.TextView;

import com.example.ministore.R;
import com.example.ministore.data.repository.AuthRepository;
import com.example.ministore.ui.auth.ResetPasswordActivity;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.Validators;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

public class ChangePasswordActivity extends BaseActivity {
    
    private TextInputEditText etOldPassword;
    private TextInputEditText etNewPassword;
    private TextInputEditText etConfirmPassword;
    private Button btnChangePassword;
    private MaterialToolbar toolbar;
    private TextView tvForgotPassword;
    
    private AuthRepository authRepository;
    private String userId;
    
    @Override
    protected void setupUI() {
        if (!isLoggedIn()) {
            showToast("Vui lòng đăng nhập để đổi mật khẩu");
            finish();
            return;
        }
        
        setContentView(R.layout.customer_activity_change_password);
        
        initViews();
        setupToolbar();
        setupClickListeners();
        
        authRepository = new AuthRepository(this);
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        etOldPassword = findViewById(R.id.et_old_password);
        etNewPassword = findViewById(R.id.et_new_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        btnChangePassword = findViewById(R.id.btn_change_password);
        tvForgotPassword = findViewById(R.id.tv_forgot_password);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }
    
    private void setupClickListeners() {
        btnChangePassword.setOnClickListener(v -> changePassword());
        tvForgotPassword.setOnClickListener(v -> navigateToResetPassword());
    }
    
    private void navigateToResetPassword() {
        Intent intent = new Intent(this, ResetPasswordActivity.class);
        startActivity(intent);
    }
    
    private void changePassword() {
        String oldPassword = getOldPassword();
        String newPassword = getNewPassword();
        String confirmPassword = getConfirmPassword();
        clearAllErrors();
        if (oldPassword.isEmpty()) {
            showFieldError(etOldPassword, "Vui lòng nhập mật khẩu cũ");
            return;
        }
        if (userId == null) {
            String userFirebaseDocId = getCurrentUserFirebaseDocId();
            int currentUserId = getCurrentUserId();
            
            if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
                userId = userFirebaseDocId;
            } else if (currentUserId != -1) {
                userId = String.valueOf(currentUserId);
            } else {
                showToast("Lỗi: Không thể xác định tài khoản. Vui lòng đăng nhập lại.");
                finish();
                return;
            }
        }
        setButtonLoading();
        authRepository.verifyOldPassword(userId, oldPassword, new AuthRepository.PasswordVerificationCallback() {
            @Override
            public void onSuccess() {
                if (validateNewPasswordFields(oldPassword, newPassword, confirmPassword)) {
                    performPasswordChange(newPassword);
                } else {
                    resetButtonState();
                }
            }
            
            @Override
            public void onError(Exception e) {
                handleOldPasswordError(e);
                resetButtonState();
            }
        });
    }
    
    // ==================== Helper Methods ====================
    
    private String getOldPassword() {
        return etOldPassword != null ? etOldPassword.getText().toString().trim() : "";
    }
    
    private String getNewPassword() {
        return etNewPassword != null ? etNewPassword.getText().toString().trim() : "";
    }
    
    private String getConfirmPassword() {
        return etConfirmPassword != null ? etConfirmPassword.getText().toString().trim() : "";
    }
    
    private void clearAllErrors() {
        if (etOldPassword != null) etOldPassword.setError(null);
        if (etNewPassword != null) etNewPassword.setError(null);
        if (etConfirmPassword != null) etConfirmPassword.setError(null);
    }
    
    private void showFieldError(TextInputEditText field, String errorMessage) {
        if (field != null) {
            field.setError(errorMessage);
            field.requestFocus();
        }
    }
    
    private void setButtonLoading() {
        if (btnChangePassword != null) {
            btnChangePassword.setEnabled(false);
            btnChangePassword.setText("Đang xử lý...");
        }
    }
    
    private void resetButtonState() {
        if (btnChangePassword != null) {
            btnChangePassword.setEnabled(true);
            btnChangePassword.setText("Đổi mật khẩu");
        }
    }
    
    private boolean validateNewPasswordFields(String oldPassword, String newPassword, String confirmPassword) {
        if (newPassword.isEmpty()) {
            showFieldError(etNewPassword, "Vui lòng nhập mật khẩu mới");
            return false;
        }
        if (!Validators.isValidPassword(newPassword)) {
            showFieldError(etNewPassword, "Mật khẩu phải có ít nhất 6 ký tự");
            return false;
        }
        if (oldPassword != null && oldPassword.equals(newPassword)) {
            showFieldError(etNewPassword, "Mật khẩu mới phải khác mật khẩu cũ");
            return false;
        }
        if (!newPassword.equals(confirmPassword)) {
            showFieldError(etConfirmPassword, "Mật khẩu xác nhận không khớp");
            return false;
        }
        
        return true;
    }
    
    private void handleOldPasswordError(Exception e) {
        String errorMessage = e != null ? e.getMessage() : "Lỗi không xác định";
        if (errorMessage.contains("Mật khẩu cũ không đúng")) {
            clearAllPasswordFields();
            showFieldError(etOldPassword, "Mật khẩu cũ không đúng");
            showToast("Mật khẩu cũ không đúng");
        } else if (errorMessage.contains("Không tìm thấy người dùng") || 
                   errorMessage.contains("Thông tin người dùng không hợp lệ")) {
            showToast(errorMessage);
            finish();
        } else {
            showToast(errorMessage);
        }
    }
    
    private void clearAllPasswordFields() {
        if (etOldPassword != null) etOldPassword.setText("");
        if (etNewPassword != null) etNewPassword.setText("");
        if (etConfirmPassword != null) etConfirmPassword.setText("");
    }
    
    private void performPasswordChange(String newPassword) {
        if (userId == null || newPassword == null || newPassword.isEmpty()) {
            showToast("Lỗi: Thông tin không hợp lệ");
            resetButtonState();
            return;
        }
        
        authRepository.changePassword(userId, newPassword, new AuthRepository.PasswordChangeCallback() {
            @Override
            public void onSuccess() {
                String userFirebaseDocId = getCurrentUserFirebaseDocId();
                if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
                    com.example.ministore.utils.NotificationManager notificationManager = 
                        com.example.ministore.utils.NotificationManager.getInstance(ChangePasswordActivity.this);
                    notificationManager.createPasswordChangeNotification(userFirebaseDocId);
                }
                
                showToast("Đổi mật khẩu thành công!");
                finish();
            }
            
            @Override
            public void onError(Exception e) {
                String errorMessage = e != null ? e.getMessage() : "Lỗi không xác định";
                showToast("Đổi mật khẩu thất bại: " + errorMessage);
                resetButtonState();
            }
        });
    }
}

