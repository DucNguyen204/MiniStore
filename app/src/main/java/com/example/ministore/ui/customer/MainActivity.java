package com.example.ministore.ui.customer;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.example.ministore.ui.customer.adapter.CategoryAdapter;
import com.example.ministore.ui.customer.adapter.ProductAdapter;
import com.example.ministore.ui.customer.adapter.BestSellingBannerAdapter;
import com.example.ministore.R;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.model.Category;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.utils.NotificationManager;
import com.example.ministore.ui.auth.LoginActivity;
import com.example.ministore.ui.customer.NotificationActivity;
import com.example.ministore.ui.common.BaseActivity;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.example.ministore.utils.CartManager;
import android.graphics.Color;
import java.util.ArrayList;
import java.util.List;


public class MainActivity extends BaseActivity {

    private RecyclerView rvCategory, rvProduct;
    private ViewPager2 viewPagerBestSelling;
    private LinearLayout indicatorDots;
    private BottomNavigationView bottomNav;
    private TextView tvSeeAll;
    private EditText etSearch;
    private View viewNotificationBadge;
    private View progressBarProducts;
    private TextView tvEmptyProducts;
    private FirebaseRepository firebaseRepository;
    private NotificationManager notificationManager;
    private ProductAdapter productAdapter;
    private CategoryAdapter categoryAdapter;
    private BestSellingBannerAdapter bestSellingBannerAdapter;
    private int selectedCategoryId = -1; // Trường legacy, giữ lại để tương thích
    private String selectedCategoryFirebaseDocumentId = null; // Firebase document ID của danh mục được chọn (null nghĩa là hiển thị tất cả sản phẩm)
    private String currentSearchQuery = "";
    
    // Handler tự động trượt banner
    private Handler autoSlideHandler;
    private Runnable autoSlideRunnable;
    private static final long AUTO_SLIDE_DELAY = 3000;
    private boolean isUserScrolling = false;
    private Handler searchDebounceHandler;
    private Runnable searchRunnable;
    private static final long SEARCH_DEBOUNCE_DELAY = 500;
    
    private ViewPager2.OnPageChangeCallback pageChangeCallback;

    @Override
    protected void setupUI() {
        setContentView(R.layout.customer_activity_main);

        rvCategory = findViewById(R.id.rvCategory);
        rvProduct  = findViewById(R.id.rvProduct);
        viewPagerBestSelling = findViewById(R.id.viewPager_best_selling);
        indicatorDots = findViewById(R.id.indicator_dots);
        bottomNav  = findViewById(R.id.bottom_nav);
        tvSeeAll   = findViewById(R.id.tvSeeAll);
        etSearch   = findViewById(R.id.etSearch);
        viewNotificationBadge = findViewById(R.id.view_notification_badge);
        progressBarProducts = findViewById(R.id.progressBar_products);
        tvEmptyProducts = findViewById(R.id.tv_empty_products);

        // Khởi tạo các manager
        firebaseRepository = FirebaseRepository.getInstance();
        notificationManager = NotificationManager.getInstance(this);
        
        searchDebounceHandler = new Handler(Looper.getMainLooper());

        rvCategory.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        categoryAdapter = new CategoryAdapter(new ArrayList<>(), this::onCategoryClick);
        rvCategory.setAdapter(categoryAdapter);

        rvProduct.setLayoutManager(new GridLayoutManager(this, 2));
        productAdapter = new ProductAdapter(new ArrayList<>(), this::onProductClick);
        productAdapter.setFirebaseRepository(firebaseRepository);
        rvProduct.setAdapter(productAdapter);

        // Banner sản phẩm bán chạy - ViewPager2 với tự động trượt
        bestSellingBannerAdapter = new BestSellingBannerAdapter(new ArrayList<>(), this::onProductClick);
        viewPagerBestSelling.setAdapter(bestSellingBannerAdapter);
        
        viewPagerBestSelling.setOrientation(ViewPager2.ORIENTATION_HORIZONTAL);

        setupIndicatorDots();
        setupPageChangeListener();
        
        setupAutoSlide();

        loadCategories();
        loadProducts();
        loadBestSellingProducts();

        setupClickListeners();
        
        setupNotificationBadge();

        bottomNav.setSelectedItemId(R.id.nav_home);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                resetHomePage();
                return true;
            }
            if (id == R.id.nav_cart) {
                startTop(CartActivity.class);
            } else if (id == R.id.nav_contact) {
                startTop(ContactActivity.class);
            } else if (id == R.id.nav_account) {
                startTop(ProfileActivity.class);
            }
            return true;
        });
        
        setupCartBadge();
    }

    private void startTop(Class<?> cls) {
        Intent i = new Intent(this, cls);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
    }

    private void setupClickListeners() {
        tvSeeAll.setOnClickListener(v -> onSeeAllClick());
        setupSearchListener();
        
        View btnBell = findViewById(R.id.btnBell);
        btnBell.setOnClickListener(v -> {
            animateBellClick(v);
            onNotificationClick();
        });
    }
    
    private void animateBellClick(View view) {
        view.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(100)
                .withEndAction(() -> view.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setDuration(100)
                        .start())
                .start();
    }

    private void setupSearchListener() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (searchRunnable != null) {
                    searchDebounceHandler.removeCallbacks(searchRunnable);
                }
                
                searchRunnable = () -> {
                    currentSearchQuery = s.toString().trim();
                    if (!currentSearchQuery.isEmpty()) {
                        selectedCategoryId = -1;
                        selectedCategoryFirebaseDocumentId = null;
                    }
                    loadProducts(); // Tải lại sản phẩm với từ khóa tìm kiếm
                };
                
                searchDebounceHandler.postDelayed(searchRunnable, SEARCH_DEBOUNCE_DELAY);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void onSeeAllClick() {
        // Điều hướng đến AllProductsActivity
        Intent intent = new Intent(this, AllProductsActivity.class);
        startActivity(intent);
    }
    

    private void resetHomePage() {
        selectedCategoryId = -1;
        selectedCategoryFirebaseDocumentId = null;
        
        currentSearchQuery = "";
        etSearch.setText("");
        
        loadProducts();
        
    }

    private void setupNotificationBadge() {
        updateNotificationBadge();
    }

    private void updateNotificationBadge() {
        try {
            if (!isLoggedIn()) {
                if (viewNotificationBadge != null) {
                    viewNotificationBadge.setVisibility(View.GONE);
                }
                return;
            }
            
            String userFirebaseDocId = getCurrentUserFirebaseDocId();
            if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty() && notificationManager != null) {
                notificationManager.getUnreadCount(userFirebaseDocId, new FirebaseRepository.IntegerCallback() {
                    @Override
                    public void onSuccess(int unreadCount) {
                        runOnUiThread(() -> {
                            if (viewNotificationBadge != null) {
                                if (unreadCount > 0) {
                                    viewNotificationBadge.setVisibility(View.VISIBLE);
                                } else {
                                    viewNotificationBadge.setVisibility(View.GONE);
                                }
                            }
                        });
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        runOnUiThread(() -> {
                            if (viewNotificationBadge != null) {
                                viewNotificationBadge.setVisibility(View.GONE);
                            }
                        });
                    }
                });
            } else {
                if (viewNotificationBadge != null) {
                    viewNotificationBadge.setVisibility(View.GONE);
                }
            }
        } catch (Exception e) {
            android.util.Log.e("MainActivity", "Error updating notification badge", e);
            if (viewNotificationBadge != null) {
                viewNotificationBadge.setVisibility(View.GONE);
            }
        }
    }
    
    /**
     * Setup cart badge for bottom navigation
     */
    private void setupCartBadge() {
        updateCartBadge();
    }
    
    /**
     * Update cart badge with current cart item count
     */
    private void updateCartBadge() {
        if (bottomNav == null) {
            return;
        }
        
        try {
            if (!isLoggedIn()) {
                removeCartBadge();
                return;
            }
            
            int userId = getCurrentUserId();
            if (userId <= 0) {
                removeCartBadge();
                return;
            }
            
            CartManager cartManager = CartManager.getInstance(this);
            cartManager.initializeForUser(userId);
            List<OrderItem> cartItems = cartManager.getCartItems();
            
            int totalQuantity = 0;
            if (cartItems != null && !cartItems.isEmpty()) {
                for (OrderItem item : cartItems) {
                    if (item != null && item.quantity > 0) {
                        totalQuantity += item.quantity;
                    }
                }
            }
            
            BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_cart);
            if (totalQuantity > 0) {
                badge.setNumber(totalQuantity);
                badge.setBackgroundColor(Color.RED);
                badge.setVisible(true);
            } else {
                removeCartBadge();
            }
        } catch (Exception e) {
            e.printStackTrace();
            removeCartBadge();
        }
    }
    

    private void removeCartBadge() {
        if (bottomNav == null) {
            return;
        }
        
        try {
            BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_cart);
            badge.setVisible(false);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void onNotificationClick() {
        if (!isLoggedIn()) {
            showToast("Vui lòng đăng nhập để xem thông báo");
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        startActivity(new Intent(this, NotificationActivity.class));
    }


    private void handleProductsError(Exception e, String context) {
        android.util.Log.e("MainActivity", "Error " + context + ": " + e.getMessage());
        productAdapter.updateProducts(new ArrayList<>());
        showEmptyState(true);
    }
    

    private List<Product> filterProductsByCategory(List<Product> products) {
        if (selectedCategoryFirebaseDocumentId == null || selectedCategoryFirebaseDocumentId.isEmpty()) {
            return products;
        }
        
        List<Product> filteredProducts = new ArrayList<>();
        for (Product p : products) {
            boolean matches = false;
            // Ưu tiên: so sánh theo Firebase document ID
            if (p.categoryFirebaseId != null && !p.categoryFirebaseId.isEmpty()) {
                matches = p.categoryFirebaseId.equals(selectedCategoryFirebaseDocumentId);
            } else {
                // Dự phòng: so sánh theo categoryId (legacy)
                matches = (p.categoryId == selectedCategoryId);
            }
            if (matches) {
                filteredProducts.add(p);
            }
        }
        return filteredProducts;
    }
    

    private void showLoadingState(boolean show) {
        if (progressBarProducts != null) {
            progressBarProducts.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (rvProduct != null) {
            rvProduct.setVisibility(show ? View.GONE : View.VISIBLE);
        }
        if (tvEmptyProducts != null) {
            tvEmptyProducts.setVisibility(View.GONE);
        }
    }
    
    private void showEmptyState(boolean show) {
        if (progressBarProducts != null) {
            progressBarProducts.setVisibility(View.GONE);
        }
        if (rvProduct != null) {
            rvProduct.setVisibility(show ? View.GONE : View.VISIBLE);
        }
        if (tvEmptyProducts != null) {
            tvEmptyProducts.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }
    
    private void loadCategories() {
        firebaseRepository.getAllCategories(new FirebaseRepository.CategoriesCallback() {
            @Override
            public void onSuccess(List<Category> categories) {
                if (categories != null && !categories.isEmpty()) {
                    categoryAdapter.updateCategories(categories);
                } else {
                    categoryAdapter.updateCategories(new ArrayList<>());
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("MainActivity", "Error loading categories: " + e.getMessage());
                categoryAdapter.updateCategories(new ArrayList<>());
            }
        });
    }

    private void loadProducts() {
        showLoadingState(true);
        
        if (!currentSearchQuery.isEmpty()) {
            firebaseRepository.searchProducts(currentSearchQuery, new FirebaseRepository.ProductsCallback() {
                @Override
                public void onSuccess(List<Product> products) {
                    showLoadingState(false);
                    if (products != null && !products.isEmpty()) {
                        productAdapter.updateProducts(products);
                        showEmptyState(false);
                    } else {
                        productAdapter.updateProducts(new ArrayList<>());
                        showEmptyState(true);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    handleProductsError(e, "searching products");
                }
            });
        } else {
            firebaseRepository.getAllProducts(new FirebaseRepository.ProductsCallback() {
                @Override
                public void onSuccess(List<Product> products) {
                    showLoadingState(false);
                    if (products != null && !products.isEmpty()) {
                        List<Product> filteredProducts = filterProductsByCategory(products);
                        if (!filteredProducts.isEmpty()) {
                            productAdapter.updateProducts(filteredProducts);
                            showEmptyState(false);
                        } else {
                            productAdapter.updateProducts(new ArrayList<>());
                            showEmptyState(true);
                        }
                    } else {
                        productAdapter.updateProducts(new ArrayList<>());
                        showEmptyState(true);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    handleProductsError(e, "loading products");
                }
            });
        }
    }

    private void onCategoryClick(Category category) {
        selectedCategoryFirebaseDocumentId = (category.firebaseDocumentId != null && !category.firebaseDocumentId.isEmpty())
            ? category.firebaseDocumentId 
            : null;
        selectedCategoryId = category.id;
        currentSearchQuery = "";
        etSearch.setText("");
        loadProducts(); // Tải lại sản phẩm cho danh mục đã chọn
    }

    private void onProductClick(Product product) {
        Intent intent = new Intent(this, ProductDetailActivity.class);
        if (product.firebaseDocumentId != null && !product.firebaseDocumentId.isEmpty()) {
            intent.putExtra("product_id_string", product.firebaseDocumentId);
        } else {
            // Dự phòng: dùng product.id nếu document ID không có sẵn
            intent.putExtra("product_id", product.id);
            intent.putExtra("product_id_string", String.valueOf(product.id));
        }
        startActivity(intent);
    }

    /**
     * Load top 3 sản phẩm bán chạy nhất từ order_items
     */
    private void loadBestSellingProducts() {
        firebaseRepository.getBestSellingProducts(3, new FirebaseRepository.ProductsCallback() {
            @Override
            public void onSuccess(List<Product> products) {
                if (products != null && !products.isEmpty()) {
                    bestSellingBannerAdapter.updateProducts(products);
                    int itemCount = products.size();
                    viewPagerBestSelling.setOffscreenPageLimit(Math.min(itemCount, 3));
                    setupIndicatorDots();
                    viewPagerBestSelling.setCurrentItem(0, false);
                    stopAutoSlide();
                    startAutoSlide();
                } else {
                    bestSellingBannerAdapter.updateProducts(new ArrayList<>());
                    indicatorDots.setVisibility(View.GONE);
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("MainActivity", "Error loading best selling products: " + e.getMessage());
                bestSellingBannerAdapter.updateProducts(new ArrayList<>());
                indicatorDots.setVisibility(View.GONE);
            }
        });
    }
    
    private int currentIndicatorCount = 0; // Track số lượng dots hiện tại
    
    /**
     * Thiết lập indicator dots - chỉ tạo lại khi số lượng thay đổi
     */
    private void setupIndicatorDots() {
        if (bestSellingBannerAdapter == null) return;
        
        int count = bestSellingBannerAdapter.getItemCount();
        
        if (count <= 1) {
            indicatorDots.setVisibility(View.GONE);
            currentIndicatorCount = 0;
            return;
        }
        
        indicatorDots.setVisibility(View.VISIBLE); if (count != currentIndicatorCount) {
            indicatorDots.removeAllViews();
            currentIndicatorCount = count;
            
            int size = (int) (8 * getResources().getDisplayMetrics().density); // 8dp
            int margin = (int) (4 * getResources().getDisplayMetrics().density);
            
            for (int i = 0; i < count; i++) {
                View dot = new View(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
                params.setMargins(margin, 0, margin, 0);
                dot.setLayoutParams(params);
                
                GradientDrawable drawable = new GradientDrawable();
                drawable.setShape(GradientDrawable.OVAL);
                drawable.setSize(size, size);
                dot.setBackground(drawable);
                
                dot.setTag(i);
                indicatorDots.addView(dot);
            }
        }
        
        int currentPosition = viewPagerBestSelling != null ? viewPagerBestSelling.getCurrentItem() : 0;
        updateIndicatorDots(currentPosition);
    }
    
    /**
     * Cập nhật indicator dots theo position hiện tại
     */
    private void updateIndicatorDots(int position) {
        if (indicatorDots == null) return;
        
        int count = indicatorDots.getChildCount();
        for (int i = 0; i < count; i++) {
            View dot = indicatorDots.getChildAt(i);
            if (dot != null) {
                GradientDrawable drawable = (GradientDrawable) dot.getBackground();
                if (i == position) {
                    drawable.setColor(ContextCompat.getColor(MainActivity.this, android.R.color.white));
                    dot.setAlpha(1.0f);
                    dot.setScaleX(1.2f);
                    dot.setScaleY(1.2f);
                } else {
                    drawable.setColor(ContextCompat.getColor(MainActivity.this, android.R.color.white));
                    dot.setAlpha(0.5f);
                    dot.setScaleX(1.0f);
                    dot.setScaleY(1.0f);
                }
            }
        }
    }
    
    /**
     * Setup page change listener để cập nhật indicator dots
     */
    private void setupPageChangeListener() {
        pageChangeCallback = new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageScrollStateChanged(int state) {
                super.onPageScrollStateChanged(state);

                if (state == ViewPager2.SCROLL_STATE_DRAGGING) {
                    isUserScrolling = true;
                } else if (state == ViewPager2.SCROLL_STATE_IDLE) {
                    // Nếu user đã vuốt xong, restart auto-slide
                    if (isUserScrolling) {
                        isUserScrolling = false;
                        stopAutoSlide();
                        startAutoSlide();
                    }
                }
            }
            
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                // Cập nhật indicator dots
                updateIndicatorDots(position);
            }
        };
        viewPagerBestSelling.registerOnPageChangeCallback(pageChangeCallback);
    }
    
    /**
     * Thiết lập auto-slide cho ViewPager2
     */
    private void setupAutoSlide() {
        if (autoSlideHandler == null) {
            autoSlideHandler = new Handler(Looper.getMainLooper());
        }
    }
    

    private void startAutoSlide() {
        if (viewPagerBestSelling == null || bestSellingBannerAdapter == null) {
            return;
        }
        
        int itemCount = bestSellingBannerAdapter.getItemCount();
        if (itemCount <= 1) {
            return;
        }
        
        stopAutoSlide();
        
        autoSlideRunnable = new Runnable() {
            @Override
            public void run() {
                if (viewPagerBestSelling != null && bestSellingBannerAdapter != null && !isUserScrolling) {
                    int currentItem = viewPagerBestSelling.getCurrentItem();
                    int totalItems = bestSellingBannerAdapter.getItemCount();
                    
                    if (totalItems > 0) {
                        int nextItem = (currentItem + 1) % totalItems;
                        isUserScrolling = false;
                        viewPagerBestSelling.setCurrentItem(nextItem, true);
                    }
                    
                    if (autoSlideHandler != null) {
                        autoSlideHandler.postDelayed(this, AUTO_SLIDE_DELAY);
                    }
                }
            }
        };
        
        if (autoSlideHandler != null) {
            autoSlideHandler.postDelayed(autoSlideRunnable, AUTO_SLIDE_DELAY);
        }
    }
    
    /**
     * Dừng auto-slide
     */
    private void stopAutoSlide() {
        if (autoSlideHandler != null && autoSlideRunnable != null) {
            autoSlideHandler.removeCallbacks(autoSlideRunnable);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNotificationBadge();
        updateCartBadge();
        bottomNav.setSelectedItemId(R.id.nav_home);
        startAutoSlide();
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        stopAutoSlide();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAutoSlide();
        
        if (searchDebounceHandler != null && searchRunnable != null) {
            searchDebounceHandler.removeCallbacks(searchRunnable);
        }
        
        if (viewPagerBestSelling != null && pageChangeCallback != null) {
            viewPagerBestSelling.unregisterOnPageChangeCallback(pageChangeCallback);
        }
    }

}
