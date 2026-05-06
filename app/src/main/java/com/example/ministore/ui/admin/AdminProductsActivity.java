package com.example.ministore.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SearchView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.admin.adapter.AdminProductAdapter;
import com.example.ministore.ui.common.BaseActivity;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.List;

public class AdminProductsActivity extends BaseActivity implements NavigationView.OnNavigationItemSelectedListener {

    private RecyclerView rvProducts;
    private SearchView searchView;
    private ImageView ivSearch;
    private Toolbar toolbar;
    private Button btnAddProduct;
    private ImageButton btnGridView;
    private ImageButton btnListView;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;

    private AdminProductAdapter productAdapter;
    private FirebaseRepository firebaseRepository;
    private List<Product> products;
    private boolean isGridView = true;
    private boolean isSearchVisible = false;

    @Override
    protected void setupUI() {
        if (!isLoggedIn() || sessionManager.getUserRole() != com.example.ministore.data.model.Role.ADMIN) {
            showToast("Bạn không có quyền truy cập");
            Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.admin_activity_products);

        initViews();
        setupToolbar();
        firebaseRepository = FirebaseRepository.getInstance();
        setupNavigationDrawer();
        setupRecyclerView();
        setupSearchView();
        setupViewToggle();
        setupAddProductButton();
        setupBackPressHandler();

        loadProducts();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        rvProducts = findViewById(R.id.rv_products);
        searchView = findViewById(R.id.search_view);
        ivSearch = findViewById(R.id.iv_search);
        btnAddProduct = findViewById(R.id.btn_add_product);
        btnGridView = findViewById(R.id.btn_grid_view);
        btnListView = findViewById(R.id.btn_list_view);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Quản lý sản phẩm");
        }
        ivSearch.setOnClickListener(v -> toggleSearchView());
    }

    private void setupNavigationDrawer() {
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);
        navigationView.setCheckedItem(R.id.nav_products);
        com.example.ministore.ui.common.AdminNavigationHelper.updateNavigationHeader(
            navigationView, sessionManager, firebaseRepository);
    }

    private void toggleSearchView() {
        isSearchVisible = !isSearchVisible;
        searchView.setVisibility(isSearchVisible ? View.VISIBLE : View.GONE);
        if (isSearchVisible) {
            searchView.setIconified(false);
            searchView.requestFocus();
        }
    }

    private void setupRecyclerView() {
        products = new ArrayList<>();
        productAdapter = new AdminProductAdapter(products, isGridView);
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        rvProducts.setAdapter(productAdapter);

        productAdapter.setOnProductActionListener(new AdminProductAdapter.OnProductActionListener() {
            @Override
            public void onEditProduct(Product product) {
                navigateToEditProduct(product);
            }

            @Override
            public void onDeleteProduct(Product product) {
                showDeleteConfirmationDialog(product);
            }

            @Override
            public void onToggleProductStatus(Product product) {
                toggleProductStatus(product);
            }
        });
    }

    private void setupSearchView() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchProducts(query);
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.isEmpty()) {
                    loadProducts();
                } else {
                    searchProducts(newText);
                }
                return false;
            }
        });
    }

    private void setupViewToggle() {
        btnGridView.setOnClickListener(v -> switchToGridView());
        btnListView.setOnClickListener(v -> switchToListView());
        updateViewToggleButtons();
    }

    private void switchToGridView() {
        if (!isGridView) {
            isGridView = true;
            rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
            productAdapter.setGridView(true);
            updateViewToggleButtons();
        }
    }

    private void switchToListView() {
        if (isGridView) {
            isGridView = false;
            rvProducts.setLayoutManager(new LinearLayoutManager(this));
            productAdapter.setGridView(false);
            updateViewToggleButtons();
        }
    }

    private void updateViewToggleButtons() {
        btnGridView.setAlpha(isGridView ? 1.0f : 0.5f);
        btnListView.setAlpha(isGridView ? 0.5f : 1.0f);
    }

    private void setupAddProductButton() {
        btnAddProduct.setOnClickListener(v -> {
            Intent intent = new Intent(AdminProductsActivity.this, AdminProductEditActivity.class);
            startActivityForResult(intent, 100);
        });
    }

    private void loadProducts() {
        firebaseRepository.getAllProductsForAdmin(new FirebaseRepository.ProductsCallback() {
            @Override
            public void onSuccess(List<Product> loadedProducts) {
                products = loadedProducts;
                productAdapter.updateProducts(products);
            }
            
            @Override
            public void onError(Exception e) {
                showToast("Lỗi khi tải danh sách sản phẩm: " + e.getMessage());
                products = new ArrayList<>();
                productAdapter.updateProducts(products);
            }
        });
    }

    private void searchProducts(String query) {
        firebaseRepository.searchProductsForAdmin(query, new FirebaseRepository.ProductsCallback() {
            @Override
            public void onSuccess(List<Product> searchResults) {
                products = searchResults;
                productAdapter.updateProducts(products);
            }
            
            @Override
            public void onError(Exception e) {
                showToast("Lỗi khi tìm kiếm: " + e.getMessage());
                products = new ArrayList<>();
                productAdapter.updateProducts(products);
            }
        });
    }

    private void navigateToEditProduct(Product product) {
        Intent intent = new Intent(this, AdminProductEditActivity.class);
        if (product.firebaseDocumentId != null && !product.firebaseDocumentId.isEmpty()) {
            intent.putExtra("product_firebase_id", product.firebaseDocumentId);
        } else {
            intent.putExtra("product_id", product.id);
        }
        Bundle bundle = new Bundle();
        bundle.putString("product_name", product.name);
        bundle.putString("product_description", product.description);
        bundle.putDouble("product_price", product.price);
        bundle.putInt("product_stock", product.stock);
        bundle.putString("product_image_url", product.imageUrl);
        bundle.putInt("product_category_id", product.categoryId);
        bundle.putBoolean("product_is_active", product.isActive);
        bundle.putBoolean("is_edit_mode", true);
        intent.putExtras(bundle);
        startActivityForResult(intent, 100);
    }

    private void toggleProductStatus(Product product) {
        boolean newStatus = !product.isActive;
        String statusText = newStatus ? "kích hoạt" : "tạm ngưng";
        
        firebaseRepository.updateProductStatus(
            product.firebaseDocumentId != null ? product.firebaseDocumentId : String.valueOf(product.id),
            newStatus,
            new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    showToast("Đã " + statusText + " sản phẩm: " + product.name);
                    loadProducts();
                }
                
                @Override
                public void onError(Exception e) {
                    showToast("Lỗi khi " + statusText + " sản phẩm: " + e.getMessage());
                }
            }
        );
    }

    private void showDeleteConfirmationDialog(Product product) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Xác nhận xóa")
            .setMessage("Bạn có chắc chắn muốn xóa sản phẩm \"" + product.name + "\"?\n\nHành động này không thể hoàn tác.")
            .setPositiveButton("Xóa", (dialog, which) -> deleteProduct(product))
            .setNegativeButton("Hủy", null)
            .show();
    }

    private void deleteProduct(Product product) {
        String productId = product.firebaseDocumentId != null ? product.firebaseDocumentId : String.valueOf(product.id);
        
        firebaseRepository.deleteProduct(productId, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                showToast("Đã xóa sản phẩm: " + product.name);
                loadProducts();
            }
            
            @Override
            public void onError(Exception e) {
                showToast("Lỗi khi xóa sản phẩm: " + e.getMessage());
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isSearchVisible && (products == null || products.isEmpty())) {
            loadProducts();
        }
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            loadProducts();
        }
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.nav_dashboard) {
            navigateToActivity(AdminMainActivity.class);
        } else if (id == R.id.nav_products) {
        } else if (id == R.id.nav_categories) {
            navigateToActivity(AdminCategoriesActivity.class);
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
