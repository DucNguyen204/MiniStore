package com.example.ministore.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;

import com.example.ministore.R;
import com.example.ministore.data.model.Category;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.Validators;

import java.util.ArrayList;
import java.util.List;


public class AdminProductEditActivity extends BaseActivity {

    private EditText etProductName;
    private EditText etProductDescription;
    private EditText etProductPrice;
    private EditText etProductStock;
    private EditText etProductImageUrl;
    private Switch switchProductStatus;
    private Spinner spinnerCategory;
    private Button btnSave;
    private Button btnCancel;
    private ProgressBar progressBar;
    private Toolbar toolbar;

    private FirebaseRepository firebaseRepository;
    private Product product;
    private boolean isEditMode;
    private String productFirebaseId; // Firebase document ID
    
    private List<Category> categories;
    private ArrayAdapter<Category> categoryAdapter;
    private Category selectedCategory;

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
        
        setContentView(R.layout.admin_activity_product_edit);

        // Get product info from intent
        Bundle bundle = getIntent().getExtras();
        if (bundle != null) {
            productFirebaseId = bundle.getString("product_firebase_id");
            if (productFirebaseId == null) {
                // Fallback to product_id if firebase_id not available
                int productId = bundle.getInt("product_id", -1);
                productFirebaseId = productId != -1 ? String.valueOf(productId) : null;
            }
            isEditMode = bundle.getBoolean("is_edit_mode", productFirebaseId != null);
        } else {
            isEditMode = false;
        }

        initViews();
        setupToolbar();
        setupClickListeners();

        // Initialize Firebase
        firebaseRepository = FirebaseRepository.getInstance();
        
        // Load categories first
        loadCategories();

        if (isEditMode && productFirebaseId != null) {
            setTitle("Chỉnh sửa sản phẩm");
            loadProductFromFirebase();
        } else {
            setTitle("Thêm sản phẩm mới");
            initializeNewProduct();
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        etProductName = findViewById(R.id.et_product_name);
        etProductDescription = findViewById(R.id.et_product_description);
        etProductPrice = findViewById(R.id.et_product_price);
        etProductStock = findViewById(R.id.et_product_stock);
        etProductImageUrl = findViewById(R.id.et_product_image_url);
        switchProductStatus = findViewById(R.id.switch_product_status);
        spinnerCategory = findViewById(R.id.spinner_category);
        btnSave = findViewById(R.id.btn_save);
        btnCancel = findViewById(R.id.btn_cancel);
        progressBar = findViewById(R.id.progress_bar);
        
        // Initialize categories list with "Chọn danh mục" placeholder
        categories = new ArrayList<>();
        // Create placeholder category for "Chọn danh mục"
        Category placeholderCategory = new Category();
        placeholderCategory.name = "Chọn danh mục";
        placeholderCategory.firebaseDocumentId = null;
        categories.add(placeholderCategory); // Add placeholder at position 0
        
        categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);
        
        // Setup spinner listener
        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    // Position 0 is "Chọn danh mục" placeholder
                    selectedCategory = null;
                } else if (position > 0 && position < categories.size()) {
                    selectedCategory = categories.get(position);
                } else {
                    selectedCategory = null;
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedCategory = null;
            }
        });
        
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
        btnSave.setOnClickListener(v -> saveProduct());
        btnCancel.setOnClickListener(v -> finish());
    }
    
    /**
     * Load categories từ Firebase
     */
    private void loadCategories() {
        // Admin cần thấy tất cả categories (kể cả không hoạt động)
        firebaseRepository.getAllCategoriesForAdmin(new FirebaseRepository.CategoriesCallback() {
            @Override
            public void onSuccess(List<Category> loadedCategories) {
                // Keep placeholder at position 0, add loaded categories after it
                if (categories.size() > 0 && categories.get(0).firebaseDocumentId == null) {
                    // Remove old categories (keep only placeholder)
                    categories.subList(1, categories.size()).clear();
                } else {
                    // If no placeholder, add it
                    Category placeholderCategory = new Category();
                    placeholderCategory.name = "Chọn danh mục";
                    placeholderCategory.firebaseDocumentId = null;
                    categories.clear();
                    categories.add(placeholderCategory);
                }
                
                // Add loaded categories
                categories.addAll(loadedCategories);
                categoryAdapter.notifyDataSetChanged();
                
                // Select category if editing product
                if (isEditMode && product != null && product.categoryFirebaseId != null) {
                    selectCategoryByFirebaseId(product.categoryFirebaseId);
                }
            }
            
            @Override
            public void onError(Exception e) {
                showToast("Lỗi khi tải danh sách danh mục: " + e.getMessage());
            }
        });
    }
    
    /**
     * Chọn category theo Firebase ID
     */
    private void selectCategoryByFirebaseId(String categoryFirebaseId) {
        for (int i = 1; i < categories.size(); i++) { // Start from 1 (skip placeholder)
            Category cat = categories.get(i);
            if (cat.firebaseDocumentId != null && cat.firebaseDocumentId.equals(categoryFirebaseId)) {
                spinnerCategory.setSelection(i);
                selectedCategory = cat;
                break;
            }
        }
    }

    /**
     * Load product từ Firebase (chính xác hơn so với từ Bundle)
     */
    private void loadProductFromFirebase() {
        showLoading(true);
        
        firebaseRepository.getProductById(productFirebaseId, new FirebaseRepository.ProductCallback() {
            @Override
            public void onSuccess(Product loadedProduct) {
                showLoading(false);
                if (loadedProduct != null) {
                    product = loadedProduct;
                    product.firebaseDocumentId = productFirebaseId;
                    displayProductDetails();
                } else {
                    showToast("Không tìm thấy sản phẩm");
                    finish();
                }
            }
            
            @Override
            public void onError(Exception e) {
                showLoading(false);
                android.util.Log.e("AdminProductEdit", "Error loading product", e);
                showToast("Lỗi khi tải thông tin sản phẩm: " + e.getMessage());
                // Fallback: try to load from bundle
                loadProductFromBundle();
            }
        });
    }

    /**
     * Fallback: Load từ Bundle nếu Firebase fail
     */
    private void loadProductFromBundle() {
        Bundle bundle = getIntent().getExtras();
        if (bundle != null) {
            product = new Product();
            product.id = bundle.getInt("product_id", -1);
            product.name = bundle.getString("product_name", "");
            product.description = bundle.getString("product_description", "");
            product.price = bundle.getDouble("product_price", 0);
            product.stock = bundle.getInt("product_stock", 0);
            product.imageUrl = bundle.getString("product_image_url", "");
            product.categoryId = bundle.getInt("product_category_id", 1);
            product.isActive = bundle.getBoolean("product_is_active", true);
            product.firebaseDocumentId = productFirebaseId;
            
            displayProductDetails();
        }
    }

    /**
     * Khởi tạo sản phẩm mới
     */
    private void initializeNewProduct() {
        product = new Product();
        product.isActive = true;
        product.categoryId = 1; // Default category
        product.stock = 0;
        product.price = 0;
    }

    /**
     * Hiển thị thông tin sản phẩm vào form
     */
    private void displayProductDetails() {
        if (product == null) return;
        
        etProductName.setText(product.name != null ? product.name : "");
        etProductDescription.setText(product.description != null ? product.description : "");
        
        // Format giá: loại bỏ phần thập phân nếu là số nguyên
        if (product.price > 0) {
            if (product.price == (long) product.price) {
                etProductPrice.setText(String.valueOf((long) product.price));
            } else {
                etProductPrice.setText(String.valueOf(product.price));
            }
        } else {
            etProductPrice.setText("");
        }
        
        etProductStock.setText(product.stock > 0 ? String.valueOf(product.stock) : "");
        etProductImageUrl.setText(product.imageUrl != null ? product.imageUrl : "");
        switchProductStatus.setChecked(product.isActive);
        
        // Select category
        if (product.categoryFirebaseId != null && !product.categoryFirebaseId.isEmpty()) {
            selectCategoryByFirebaseId(product.categoryFirebaseId);
        }
    }

    /**
     * Lưu sản phẩm (tạo mới hoặc cập nhật)
     */
    private void saveProduct() {
        // Clear previous errors
        clearAllErrors();
        
        // Get input values
        String name = Validators.cleanString(etProductName.getText().toString());
        String description = Validators.cleanString(etProductDescription.getText().toString());
        String priceStr = etProductPrice.getText().toString().trim();
        String stockStr = etProductStock.getText().toString().trim();
        String imageUrl = Validators.cleanString(etProductImageUrl.getText().toString());
        boolean isActive = switchProductStatus.isChecked();

        // Validate input
        if (!validateInput(name, description, priceStr, stockStr, imageUrl)) {
            return;
        }

        // Parse values
        double price = Double.parseDouble(priceStr);
        int stock = Integer.parseInt(stockStr);

        if (isEditMode) {
            // Update existing product
            updateProductData(name, description, price, stock, imageUrl, isActive);
            updateProduct();
        } else {
            // Create new product
            createNewProduct(name, description, price, stock, imageUrl, isActive);
        }
    }

    /**
     * Cập nhật dữ liệu product object
     */
    private void updateProductData(String name, String description, double price, 
                                  int stock, String imageUrl, boolean isActive) {
        if (product == null) {
            product = new Product();
        }
        product.name = name;
        product.description = description;
        product.price = price;
        product.stock = stock;
        product.imageUrl = imageUrl;
        product.isActive = isActive;
        
        // Update category
        if (selectedCategory != null) {
            product.categoryId = selectedCategory.id;
            product.categoryFirebaseId = selectedCategory.firebaseDocumentId;
        }
    }

    /**
     * Tạo product object mới
     */
    private void createNewProduct(String name, String description, double price, 
                                  int stock, String imageUrl, boolean isActive) {
        product = new Product();
        product.name = name;
        product.description = description;
        product.price = price;
        product.stock = stock;
        product.imageUrl = imageUrl;
        product.isActive = isActive;
        
        // Set category from selected category
        if (selectedCategory != null) {
            product.categoryId = selectedCategory.id;
            product.categoryFirebaseId = selectedCategory.firebaseDocumentId;
        } else {
            // Default: use first category if available
            if (!categories.isEmpty()) {
                Category firstCategory = categories.get(0);
                product.categoryId = firstCategory.id;
                product.categoryFirebaseId = firstCategory.firebaseDocumentId;
            } else {
                product.categoryId = 1; // Fallback
            }
        }
        
        createProduct();
    }

    /**
     * Validate input fields
     */
    private boolean validateInput(String name, String description, String priceStr, 
                                  String stockStr, String imageUrl) {
        boolean isValid = true;
        
        // Validate category
        if (selectedCategory == null && spinnerCategory.getSelectedItemPosition() == 0) {
            showToast("Vui lòng chọn danh mục");
            isValid = false;
        }

        // Validate name
        if (TextUtils.isEmpty(name)) {
            setFieldError(etProductName, "Vui lòng nhập tên sản phẩm");
            isValid = false;
        } else if (name.length() < 3) {
            setFieldError(etProductName, "Tên sản phẩm phải có ít nhất 3 ký tự");
            isValid = false;
        }

        // Validate description
        if (TextUtils.isEmpty(description)) {
            setFieldError(etProductDescription, "Vui lòng nhập mô tả sản phẩm");
            isValid = false;
        } else if (description.length() < 10) {
            setFieldError(etProductDescription, "Mô tả sản phẩm phải có ít nhất 10 ký tự");
            isValid = false;
        }

        // Validate price
        if (TextUtils.isEmpty(priceStr)) {
            setFieldError(etProductPrice, "Vui lòng nhập giá sản phẩm");
            isValid = false;
        } else {
            try {
                double price = Double.parseDouble(priceStr);
                if (!Validators.isValidPrice(price)) {
                    setFieldError(etProductPrice, "Giá sản phẩm phải lớn hơn 0");
                    isValid = false;
                }
            } catch (NumberFormatException e) {
                setFieldError(etProductPrice, "Giá sản phẩm không hợp lệ");
                isValid = false;
            }
        }

        // Validate stock
        if (TextUtils.isEmpty(stockStr)) {
            setFieldError(etProductStock, "Vui lòng nhập số lượng tồn kho");
            isValid = false;
        } else {
            try {
                int stock = Integer.parseInt(stockStr);
                if (!Validators.isValidQuantity(stock)) {
                    setFieldError(etProductStock, "Số lượng tồn kho phải lớn hơn 0");
                    isValid = false;
                }
            } catch (NumberFormatException e) {
                setFieldError(etProductStock, "Số lượng tồn kho không hợp lệ");
                isValid = false;
            }
        }

        // Validate image URL (optional but should be valid if provided)
        if (!TextUtils.isEmpty(imageUrl) && !android.util.Patterns.WEB_URL.matcher(imageUrl).matches()) {
            setFieldError(etProductImageUrl, "URL ảnh không hợp lệ");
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
        etProductName.setError(null);
        etProductDescription.setError(null);
        etProductPrice.setError(null);
        etProductStock.setError(null);
        etProductImageUrl.setError(null);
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
     * Tạo sản phẩm mới
     */
    private void createProduct() {
        showLoading(true);
        
        firebaseRepository.insertProduct(product, new FirebaseRepository.StringCallback() {
            @Override
            public void onSuccess(String productId) {
                showLoading(false);
                showToast("Thêm sản phẩm thành công!");
                setResult(RESULT_OK);
                finish();
            }
            
            @Override
            public void onError(Exception e) {
                showLoading(false);
                android.util.Log.e("AdminProductEdit", "Error creating product", e);
                showToast("Lỗi khi thêm sản phẩm: " + e.getMessage());
            }
        });
    }

    /**
     * Cập nhật sản phẩm
     */
    private void updateProduct() {
        if (product == null || productFirebaseId == null) {
            showToast("Lỗi: Không tìm thấy thông tin sản phẩm");
            return;
        }
        
        showLoading(true);
        
        // Use firebaseDocumentId if available, otherwise use productFirebaseId
        String productId = product.firebaseDocumentId != null ? product.firebaseDocumentId : productFirebaseId;
        
        firebaseRepository.updateProduct(productId, product, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                showLoading(false);
                showToast("Cập nhật sản phẩm thành công!");
                setResult(RESULT_OK);
                finish();
            }
            
            @Override
            public void onError(Exception e) {
                showLoading(false);
                android.util.Log.e("AdminProductEdit", "Error updating product", e);
                showToast("Lỗi khi cập nhật sản phẩm: " + e.getMessage());
            }
        });
    }
}
