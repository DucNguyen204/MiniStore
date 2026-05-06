package com.example.ministore.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.model.Category;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.admin.adapter.AdminCategoryAdapter;
import com.example.ministore.ui.common.BaseActivity;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.List;

public class AdminCategoriesActivity extends BaseActivity implements NavigationView.OnNavigationItemSelectedListener {

    private RecyclerView rvCategories;
    private Toolbar toolbar;
    private Button btnAddCategory;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;

    private AdminCategoryAdapter categoryAdapter;
    private FirebaseRepository firebaseRepository;
    private List<Category> categories;

    @Override
    protected void setupUI() {
        if (!isLoggedIn() || sessionManager.getUserRole() != com.example.ministore.data.model.Role.ADMIN) {
            showToast("Bạn không có quyền truy cập");
            Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.admin_activity_categories);

        initViews();
        setupToolbar();
        firebaseRepository = FirebaseRepository.getInstance();
        setupNavigationDrawer();
        setupRecyclerView();
        setupAddCategoryButton();
        setupBackPressHandler();

        loadCategories();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        rvCategories = findViewById(R.id.rv_categories);
        btnAddCategory = findViewById(R.id.btn_add_category);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Quản lý danh mục");
        }
    }

    private void setupNavigationDrawer() {
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);
        navigationView.setCheckedItem(R.id.nav_categories);
        com.example.ministore.ui.common.AdminNavigationHelper.updateNavigationHeader(
            navigationView, sessionManager, firebaseRepository);
    }

    private void setupRecyclerView() {
        categories = new ArrayList<>();
        categoryAdapter = new AdminCategoryAdapter(categories);
        rvCategories.setLayoutManager(new GridLayoutManager(this, 2));
        rvCategories.setAdapter(categoryAdapter);

        categoryAdapter.setOnCategoryActionListener(new AdminCategoryAdapter.OnCategoryActionListener() {
            @Override
            public void onEditCategory(Category category) {
                navigateToEditCategory(category);
            }

            @Override
            public void onDeleteCategory(Category category) {
                showDeleteConfirmationDialog(category);
            }

            @Override
            public void onToggleCategoryStatus(Category category) {
                toggleCategoryStatus(category);
            }
        });
    }

    private void setupAddCategoryButton() {
        btnAddCategory.setOnClickListener(v -> {
            Intent intent = new Intent(AdminCategoriesActivity.this, AdminCategoryEditActivity.class);
            startActivityForResult(intent, 100);
        });
    }

    private void loadCategories() {
        firebaseRepository.getAllCategoriesForAdmin(new FirebaseRepository.CategoriesCallback() {
            @Override
            public void onSuccess(List<Category> loadedCategories) {
                categories = loadedCategories;
                categoryAdapter.updateCategories(categories);
            }
            
            @Override
            public void onError(Exception e) {
                showToast("Lỗi khi tải danh sách danh mục: " + e.getMessage());
                categories = new ArrayList<>();
                categoryAdapter.updateCategories(categories);
            }
        });
    }

    private void navigateToEditCategory(Category category) {
        Intent intent = new Intent(this, AdminCategoryEditActivity.class);
        if (category.firebaseDocumentId != null && !category.firebaseDocumentId.isEmpty()) {
            intent.putExtra("category_firebase_id", category.firebaseDocumentId);
        } else {
            intent.putExtra("category_id", category.id);
        }
        Bundle bundle = new Bundle();
        bundle.putString("category_name", category.name);
        bundle.putString("category_description", category.description);
        bundle.putString("category_image_url", category.imageUrl);
        bundle.putBoolean("category_is_active", category.isActive);
        bundle.putBoolean("is_edit_mode", true);
        intent.putExtras(bundle);
        startActivityForResult(intent, 100);
    }

    private void toggleCategoryStatus(Category category) {
        boolean newStatus = !category.isActive;
        String statusText = newStatus ? "kích hoạt" : "tạm ngưng";
        
        firebaseRepository.updateCategoryStatus(
            category.firebaseDocumentId != null ? category.firebaseDocumentId : String.valueOf(category.id),
            newStatus,
            new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    showToast("Đã " + statusText + " danh mục: " + category.name);
                    loadCategories();
                }
                
                @Override
                public void onError(Exception e) {
                    showToast("Lỗi khi " + statusText + " danh mục: " + e.getMessage());
                }
            }
        );
    }

    private void showDeleteConfirmationDialog(Category category) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Xác nhận xóa")
            .setMessage("Bạn có chắc chắn muốn xóa danh mục \"" + category.name + "\"?\n\nHành động này không thể hoàn tác.")
            .setPositiveButton("Xóa", (dialog, which) -> deleteCategory(category))
            .setNegativeButton("Hủy", null)
            .show();
    }

    private void deleteCategory(Category category) {
        String categoryId = category.firebaseDocumentId != null ? category.firebaseDocumentId : String.valueOf(category.id);
        
        firebaseRepository.deleteCategory(categoryId, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                showToast("Đã xóa danh mục: " + category.name);
                loadCategories();
            }
            
            @Override
            public void onError(Exception e) {
                showToast("Lỗi khi xóa danh mục: " + e.getMessage());
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            loadCategories();
        }
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.nav_dashboard) {
            navigateToActivity(AdminMainActivity.class);
        } else if (id == R.id.nav_products) {
            navigateToActivity(AdminProductsActivity.class);
        } else if (id == R.id.nav_categories) {
        } else if (id == R.id.nav_orders) {
            navigateToActivity(AdminOrdersActivity.class);
        } else if (id == R.id.nav_users) {
            navigateToActivity(AdminUsersActivity.class);
        } else if (id == R.id.nav_statistics) {
            navigateToActivity(AdminStatisticsActivity.class);
        } else if (id == R.id.nav_logout) {
            logout();
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
    
    private void navigateToActivity(Class<?> activityClass) {
        Intent intent = new Intent(this, activityClass);
        startActivity(intent);
        finish();
    }

    private void logout() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupBackPressHandler() {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    finish();
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }
}

