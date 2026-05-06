package com.example.ministore.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;

import com.example.ministore.R;
import com.example.ministore.data.model.Category;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.Validators;

/**
 * Activity thêm/sửa danh mục trong admin
 * Chức năng: thêm danh mục mới hoặc chỉnh sửa danh mục hiện có
 * Cho phép chỉnh sửa: tên, mô tả, hình ảnh, trạng thái
 * Kiểm tra tính hợp lệ của đầu vào trước khi lưu
 * Kiểm tra quyền ADMIN trước khi cho phép truy cập
 */
public class AdminCategoryEditActivity extends BaseActivity {

    private EditText etCategoryName;
    private EditText etCategoryDescription;
    private EditText etCategoryImageUrl;
    private Switch switchCategoryStatus;
    private Button btnSave;
    private Button btnCancel;
    private ProgressBar progressBar;
    private Toolbar toolbar;

    private FirebaseRepository firebaseRepository;
    private Category category;
    private boolean isEditMode;
    private String categoryFirebaseId; // Firebase document ID

    @Override
    protected void setupUI() {
        // Check if user is logged in and is ADMIN
        if (!isLoggedIn() || sessionManager.getUserRole() != com.example.ministore.data.model.Role.ADMIN) {
            showToast("Bạn không có quyền truy cập");
            Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.admin_activity_category_edit);

        // Get category info from intent
        Bundle bundle = getIntent().getExtras();
        if (bundle != null) {
            categoryFirebaseId = bundle.getString("category_firebase_id");
            if (categoryFirebaseId == null) {
                // Fallback to category_id if firebase_id not available
                int categoryId = bundle.getInt("category_id", -1);
                categoryFirebaseId = categoryId != -1 ? String.valueOf(categoryId) : null;
            }
            isEditMode = bundle.getBoolean("is_edit_mode", categoryFirebaseId != null);
        } else {
            isEditMode = false;
        }

        initViews();
        setupToolbar();
        setupClickListeners();

        // Initialize Firebase
        firebaseRepository = FirebaseRepository.getInstance();

        if (isEditMode && categoryFirebaseId != null) {
            setTitle("Chỉnh sửa danh mục");
            loadCategoryFromFirebase();
        } else {
            setTitle("Thêm danh mục mới");
            initializeNewCategory();
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        etCategoryName = findViewById(R.id.et_category_name);
        etCategoryDescription = findViewById(R.id.et_category_description);
        etCategoryImageUrl = findViewById(R.id.et_category_image_url);
        switchCategoryStatus = findViewById(R.id.switch_category_status);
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
        btnSave.setOnClickListener(v -> saveCategory());
        btnCancel.setOnClickListener(v -> finish());
    }

    /**
     * Load category từ Firebase (chính xác hơn so với từ Bundle)
     */
    private void loadCategoryFromFirebase() {
        showLoading(true);
        
        firebaseRepository.getCategoryById(categoryFirebaseId, new FirebaseRepository.CategoryCallback() {
            @Override
            public void onSuccess(Category loadedCategory) {
                showLoading(false);
                if (loadedCategory != null) {
                    category = loadedCategory;
                    category.firebaseDocumentId = categoryFirebaseId;
                    displayCategoryDetails();
                } else {
                    showToast("Không tìm thấy danh mục");
                    finish();
                }
            }
            
            @Override
            public void onError(Exception e) {
                showLoading(false);
                android.util.Log.e("AdminCategoryEdit", "Error loading category", e);
                showToast("Lỗi khi tải thông tin danh mục: " + e.getMessage());
                // Fallback: try to load from bundle
                loadCategoryFromBundle();
            }
        });
    }

    /**
     * Fallback: Load từ Bundle nếu Firebase fail
     */
    private void loadCategoryFromBundle() {
        Bundle bundle = getIntent().getExtras();
        if (bundle != null) {
            category = new Category();
            category.id = bundle.getInt("category_id", -1);
            category.name = bundle.getString("category_name", "");
            category.description = bundle.getString("category_description", "");
            category.imageUrl = bundle.getString("category_image_url", "");
            category.isActive = bundle.getBoolean("category_is_active", true);
            category.firebaseDocumentId = categoryFirebaseId;
            
            displayCategoryDetails();
        }
    }

    /**
     * Khởi tạo danh mục mới
     */
    private void initializeNewCategory() {
        category = new Category();
        category.isActive = true;
    }

    /**
     * Hiển thị thông tin danh mục vào form
     */
    private void displayCategoryDetails() {
        if (category == null) return;
        
        etCategoryName.setText(category.name != null ? category.name : "");
        etCategoryDescription.setText(category.description != null ? category.description : "");
        etCategoryImageUrl.setText(category.imageUrl != null ? category.imageUrl : "");
        switchCategoryStatus.setChecked(category.isActive);
    }

    /**
     * Lưu danh mục (tạo mới hoặc cập nhật)
     */
    private void saveCategory() {
        // Clear previous errors
        clearAllErrors();
        
        // Get input values
        String name = Validators.cleanString(etCategoryName.getText().toString());
        String description = Validators.cleanString(etCategoryDescription.getText().toString());
        String imageUrl = Validators.cleanString(etCategoryImageUrl.getText().toString());
        boolean isActive = switchCategoryStatus.isChecked();

        // Validate input
        if (!validateInput(name, description, imageUrl)) {
            return;
        }

        if (isEditMode) {
            // Update existing category
            updateCategoryData(name, description, imageUrl, isActive);
            updateCategory();
        } else {
            // Create new category
            createNewCategory(name, description, imageUrl, isActive);
        }
    }

    /**
     * Cập nhật dữ liệu category object
     */
    private void updateCategoryData(String name, String description, String imageUrl, boolean isActive) {
        if (category == null) {
            category = new Category();
        }
        category.name = name;
        category.description = description;
        category.imageUrl = imageUrl;
        category.isActive = isActive;
    }

    /**
     * Tạo category object mới
     */
    private void createNewCategory(String name, String description, String imageUrl, boolean isActive) {
        category = new Category();
        category.name = name;
        category.description = description;
        category.imageUrl = imageUrl;
        category.isActive = isActive;
        category.createdAt = System.currentTimeMillis();
        category.updatedAt = System.currentTimeMillis();
        
        createCategory();
    }

    /**
     * Validate input fields
     */
    private boolean validateInput(String name, String description, String imageUrl) {
        boolean isValid = true;

        // Validate name
        if (TextUtils.isEmpty(name)) {
            setFieldError(etCategoryName, "Vui lòng nhập tên danh mục");
            isValid = false;
        } else if (name.length() < 2) {
            setFieldError(etCategoryName, "Tên danh mục phải có ít nhất 2 ký tự");
            isValid = false;
        }

        // Validate description
        if (TextUtils.isEmpty(description)) {
            setFieldError(etCategoryDescription, "Vui lòng nhập mô tả danh mục");
            isValid = false;
        } else if (description.length() < 5) {
            setFieldError(etCategoryDescription, "Mô tả danh mục phải có ít nhất 5 ký tự");
            isValid = false;
        }

        // Validate image URL (optional but should be valid if provided)
        if (!TextUtils.isEmpty(imageUrl) && !android.util.Patterns.WEB_URL.matcher(imageUrl).matches()) {
            setFieldError(etCategoryImageUrl, "URL ảnh không hợp lệ");
            isValid = false;
        }

        return isValid;
    }

    /**
     * Set error cho field và focus vào đó
     */
    private void setFieldError(EditText field, String error) {
        field.setError(error);
        field.requestFocus();
    }

    /**
     * Clear all errors
     */
    private void clearAllErrors() {
        etCategoryName.setError(null);
        etCategoryDescription.setError(null);
        etCategoryImageUrl.setError(null);
    }

    /**
     * Show/hide loading indicator
     */
    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        btnSave.setEnabled(!show);
        btnCancel.setEnabled(!show);
        btnSave.setText(show ? (isEditMode ? "Đang cập nhật..." : "Đang lưu...") : "Lưu");
    }

    /**
     * Tạo danh mục mới
     */
    private void createCategory() {
        showLoading(true);
        
        firebaseRepository.insertCategory(category, new FirebaseRepository.StringCallback() {
            @Override
            public void onSuccess(String categoryId) {
                showLoading(false);
                showToast("Thêm danh mục thành công!");
                setResult(RESULT_OK);
                finish();
            }
            
            @Override
            public void onError(Exception e) {
                showLoading(false);
                android.util.Log.e("AdminCategoryEdit", "Error creating category", e);
                showToast("Lỗi khi thêm danh mục: " + e.getMessage());
            }
        });
    }

    /**
     * Cập nhật danh mục
     */
    private void updateCategory() {
        if (category == null || categoryFirebaseId == null) {
            showToast("Lỗi: Không tìm thấy thông tin danh mục");
            return;
        }
        
        showLoading(true);

        String categoryId = category.firebaseDocumentId != null ? category.firebaseDocumentId : categoryFirebaseId;
        
        firebaseRepository.updateCategory(categoryId, category, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                showLoading(false);
                showToast("Cập nhật danh mục thành công!");
                setResult(RESULT_OK);
                finish();
            }
            
            @Override
            public void onError(Exception e) {
                showLoading(false);
                android.util.Log.e("AdminCategoryEdit", "Error updating category", e);
                showToast("Lỗi khi cập nhật danh mục: " + e.getMessage());
            }
        });
    }
}

