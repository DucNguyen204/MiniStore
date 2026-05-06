package com.example.ministore.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.admin.adapter.AdminProductAdapter;
import com.example.ministore.ui.common.BaseActivity;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class AdminMainActivity extends BaseActivity implements NavigationView.OnNavigationItemSelectedListener {

    private Toolbar toolbar;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private RecyclerView rvProducts;
    private TextView tvTotalProducts;
    private TextView tvTotalOrders;

    private AdminProductAdapter productAdapter;
    private List<com.example.ministore.data.model.Product> products;
    private FirebaseRepository firebaseRepository;

    @Override
    protected void setupUI() {
        if (!isLoggedIn() || sessionManager.getUserRole() != com.example.ministore.data.model.Role.ADMIN) {
            showToast("Bạn không có quyền truy cập");
            Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.admin_activity_main);

        initViews();
        setupToolbar();
        firebaseRepository = FirebaseRepository.getInstance();
        setupNavigationDrawer();
        setupRecyclerView();
        setupBackPressHandler();

        loadStatistics();
        loadProducts();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        rvProducts = findViewById(R.id.rv_products);
        tvTotalProducts = findViewById(R.id.tv_total_products);
        tvTotalOrders = findViewById(R.id.tv_total_orders);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle("Admin Dashboard");
    }

    private void setupNavigationDrawer() {
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);
        navigationView.setCheckedItem(R.id.nav_dashboard);
        com.example.ministore.ui.common.AdminNavigationHelper.updateNavigationHeader(
            navigationView, sessionManager, firebaseRepository);
    }

    private void setupRecyclerView() {
        products = new ArrayList<>();
        productAdapter = new AdminProductAdapter(products, true);
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        rvProducts.setAdapter(productAdapter);
        productAdapter.setOnProductActionListener(new AdminProductAdapter.OnProductActionListener() {
            @Override
            public void onEditProduct(com.example.ministore.data.model.Product product) {
            }

            @Override
            public void onDeleteProduct(com.example.ministore.data.model.Product product) {
            }

            @Override
            public void onToggleProductStatus(com.example.ministore.data.model.Product product) {
            }
        });
    }

    private void loadStatistics() {
        android.util.Log.d("AdminMainActivity", "Loading dashboard statistics from Firebase");
        firebaseRepository.getAllProducts(new FirebaseRepository.ProductsCallback() {
            @Override
            public void onSuccess(List<com.example.ministore.data.model.Product> allProducts) {
                int totalProducts = allProducts != null ? allProducts.size() : 0;
                tvTotalProducts.setText(String.valueOf(totalProducts));
                
                android.util.Log.d("AdminMainActivity", "Total products: " + totalProducts);
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminMainActivity", "Error loading products count: " + e.getMessage());
                tvTotalProducts.setText("0");
            }
        });
        loadTodayOrdersCount();
    }
    
    private void loadTodayOrdersCount() {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);
        Date startOfDay = calendar.getTime();
        
        calendar.add(java.util.Calendar.DAY_OF_MONTH, 1);
        Date endOfDay = calendar.getTime();
        
        firebaseRepository.getOrdersCountByDate(startOfDay, endOfDay, new FirebaseRepository.IntegerCallback() {
            @Override
            public void onSuccess(int count) {
                tvTotalOrders.setText(String.valueOf(count));
                android.util.Log.d("AdminMainActivity", "Today orders count: " + count);
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminMainActivity", "Error loading today orders count: " + e.getMessage());
                tvTotalOrders.setText("0");
            }
        });
    }

    private void loadProducts() {
        android.util.Log.d("AdminMainActivity", "Loading top 10 best selling products from Firebase");
        
        firebaseRepository.getBestSellingProducts(10, new FirebaseRepository.ProductsCallback() {
            @Override
            public void onSuccess(List<com.example.ministore.data.model.Product> bestSellingProducts) {
                if (bestSellingProducts != null && !bestSellingProducts.isEmpty()) {
                    android.util.Log.d("AdminMainActivity", "Found " + bestSellingProducts.size() + " best selling products");
                    products.clear();
                    products.addAll(bestSellingProducts);
                    productAdapter.updateProducts(products);
                } else {
                    android.util.Log.w("AdminMainActivity", "No best selling products found");
                    products.clear();
                    productAdapter.updateProducts(products);
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminMainActivity", "Error loading best selling products: " + e.getMessage());
                products.clear();
                productAdapter.updateProducts(products);
            }
        });
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.nav_dashboard) {
        } else if (id == R.id.nav_products) {
            navigateToActivity(AdminProductsActivity.class);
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
