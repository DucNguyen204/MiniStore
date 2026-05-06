package com.example.ministore.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Switch;

import androidx.appcompat.widget.Toolbar;

import com.example.ministore.R;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.common.BaseActivity;
import com.google.android.material.textfield.TextInputEditText;

public class AdminUserEditActivity extends BaseActivity {

    private TextInputEditText etUsername;
    private TextInputEditText etEmail;
    private TextInputEditText etFullName;
    private TextInputEditText etPhone;
    private TextInputEditText etAvatar;
    private Switch switchUserStatus;
    private Button btnSave;
    private Button btnCancel;
    private ProgressBar progressBar;
    private Toolbar toolbar;

    private FirebaseRepository firebaseRepository;
    private UserAccount user;
    private String userFirebaseId; // Firebase document ID

    @Override
    protected void setupUI() {

        if (!isLoggedIn() || sessionManager.getUserRole() != com.example.ministore.data.model.Role.ADMIN) {
            showToast("Bạn không có quyền truy cập");
            Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.admin_activity_user_edit);

        Bundle bundle = getIntent().getExtras();
        if (bundle != null) {
            userFirebaseId = bundle.getString("user_firebase_id");
            if (userFirebaseId == null) {
                // Fallback to user_id if firebase_id not available
                int userId = bundle.getInt("user_id", -1);
                userFirebaseId = userId != -1 ? String.valueOf(userId) : null;
            }
        }

        initViews();
        setupToolbar();
        setupClickListeners();

        firebaseRepository = FirebaseRepository.getInstance();

        if (userFirebaseId != null) {
            setTitle("Chỉnh sửa người dùng");
            loadUserFromFirebase();
        } else {
            showToast("Không tìm thấy thông tin người dùng");
            finish();
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        etUsername = findViewById(R.id.et_username);
        etEmail = findViewById(R.id.et_email);
        etFullName = findViewById(R.id.et_full_name);
        etPhone = findViewById(R.id.et_phone);
        etAvatar = findViewById(R.id.et_avatar);
        switchUserStatus = findViewById(R.id.switch_user_status);
        btnSave = findViewById(R.id.btn_save);
        btnCancel = findViewById(R.id.btn_cancel);
        progressBar = findViewById(R.id.progress_bar);
        
        // Hide progress bar initially
        if (progressBar != null) {
            progressBar.setVisibility(View.GONE);
        }
    }

    private void setupToolbar() {
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setDisplayShowHomeEnabled(true);
            }
            toolbar.setNavigationOnClickListener(v -> finish());
        }
    }

    private void setupClickListeners() {
        btnSave.setOnClickListener(v -> saveUser());
        btnCancel.setOnClickListener(v -> finish());
    }

    /**
     * Load user từ Firebase
     */
    private void loadUserFromFirebase() {
        showLoading(true);
        
        firebaseRepository.getUserById(userFirebaseId, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount loadedUser) {
                showLoading(false);
                if (loadedUser != null) {
                    user = loadedUser;
                    user.firebaseDocumentId = userFirebaseId;
                    displayUserDetails();
                } else {
                    showToast("Không tìm thấy người dùng");
                    finish();
                }
            }
            
            @Override
            public void onError(Exception e) {
                showLoading(false);
                android.util.Log.e("AdminUserEdit", "Error loading user", e);
                showToast("Lỗi khi tải thông tin người dùng: " + e.getMessage());
                finish();
            }
        });
    }

    /**
     * Hiển thị thông tin user
     */
    private void displayUserDetails() {
        if (user == null) return;

        etUsername.setText(user.username != null ? user.username : "");
        etEmail.setText(user.email != null ? user.email : "");
        etFullName.setText(user.fullName != null ? user.fullName : "");
        etPhone.setText(user.phone != null ? user.phone : "");
        etAvatar.setText(user.avatar != null ? user.avatar : "");
        switchUserStatus.setChecked(user.isActive);
    }

    /**
     * Lưu thông tin user
     */
    private void saveUser() {
        if (user == null) {
            showToast("Không tìm thấy thông tin người dùng");
            return;
        }

        // Validate input
        String email = etEmail.getText().toString().trim();
        String fullName = etFullName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String avatar = etAvatar.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            showToast("Vui lòng nhập email");
            etEmail.requestFocus();
            return;
        }

        if (!com.example.ministore.utils.Validators.isValidEmail(email)) {
            showToast("Email không hợp lệ");
            etEmail.requestFocus();
            return;
        }

        // Update user object
        user.email = email;
        user.fullName = fullName;
        user.phone = phone;
        user.avatar = avatar;
        user.isActive = switchUserStatus.isChecked();
        user.updatedAt = System.currentTimeMillis();

        // Save to Firebase
        showLoading(true);
        firebaseRepository.updateUser(userFirebaseId, user, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                showLoading(false);
                showToast("Cập nhật thông tin người dùng thành công");
                // Return result to parent activity
                setResult(RESULT_OK);
                finish();
            }
            
            @Override
            public void onError(Exception e) {
                showLoading(false);
                android.util.Log.e("AdminUserEdit", "Error updating user", e);
                showToast("Lỗi khi cập nhật thông tin: " + e.getMessage());
            }
        });
    }

    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        btnSave.setEnabled(!show);
        btnCancel.setEnabled(!show);
    }
}

