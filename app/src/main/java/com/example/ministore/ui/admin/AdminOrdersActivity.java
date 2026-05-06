package com.example.ministore.ui.admin;

import android.content.Intent;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.activity.OnBackPressedCallback;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.model.Order;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.admin.adapter.AdminOrderAdapter;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.EmailService;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.List;


public class AdminOrdersActivity extends BaseActivity implements NavigationView.OnNavigationItemSelectedListener {

    private RecyclerView rvOrders;
    private Toolbar toolbar;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private SearchView searchView;
    private ImageView ivSearch;

    private AdminOrderAdapter orderAdapter;
    private FirebaseRepository firebaseRepository;
    private List<Order> allOrders;
    private List<Order> filteredOrders;
    private String currentFilter = "ALL";
    private String searchQuery = "";
    private boolean isSearchVisible = false;

    private TextView tabAll, tabPending, tabConfirmed, tabShipping, tabDelivered, tabCancelled;

    @Override
    protected void setupUI() {
        if (!isLoggedIn() || sessionManager.getUserRole() != com.example.ministore.data.model.Role.ADMIN) {
            showToast("Bạn không có quyền truy cập");
            Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.admin_activity_orders);

        initViews();
        setupToolbar();

        firebaseRepository = FirebaseRepository.getInstance();
        
        setupNavigationDrawer();
        setupRecyclerView();
        setupStatusTabs();
        setupSearchView();
        setupBackPressHandler();

        loadOrders();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        rvOrders = findViewById(R.id.rv_orders);
        searchView = findViewById(R.id.search_view);
        ivSearch = findViewById(R.id.iv_search);
        
        // Các tab lọc trạng thái
        tabAll = findViewById(R.id.tab_all);
        tabPending = findViewById(R.id.tab_pending);
        tabConfirmed = findViewById(R.id.tab_confirmed);
        tabShipping = findViewById(R.id.tab_shipping);
        tabDelivered = findViewById(R.id.tab_delivered);
        tabCancelled = findViewById(R.id.tab_cancelled);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Quản lý đơn hàng");
        }

        ivSearch.setOnClickListener(v -> toggleSearchView());
    }
    
    private void toggleSearchView() {
        isSearchVisible = !isSearchVisible;
        searchView.setVisibility(isSearchVisible ? View.VISIBLE : View.GONE);
        if (isSearchVisible) {
            searchView.setIconified(false);
            searchView.requestFocus();
        } else {
            // Xóa tìm kiếm khi ẩn
            searchView.setQuery("", false);
            searchQuery = "";
            applyFilters();
        }
    }
    
    private void setupSearchView() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.isEmpty()) {
                    searchQuery = "";
                    applyFilters();
                } else {
                    performSearch(newText);
                }
                return false;
            }
        });
    }
    
    private void performSearch(String query) {
        String trimmedQuery = query.trim().toUpperCase();
        if (!TextUtils.isEmpty(trimmedQuery)) {
            if (trimmedQuery.startsWith("ORD")) {
                searchQuery = trimmedQuery;
            } else if (trimmedQuery.matches("\\d+")) {
                // Nếu chỉ là số, thêm tiền tố ORD
                searchQuery = "ORD" + trimmedQuery;
            } else {
                searchQuery = trimmedQuery;
            }
        } else {
            searchQuery = "";
        }
        applyFilters();
    }

    private void setupNavigationDrawer() {
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);

        navigationView.setCheckedItem(R.id.nav_orders);

        com.example.ministore.ui.common.AdminNavigationHelper.updateNavigationHeader(
            navigationView, sessionManager, firebaseRepository);
    }

    private void setupRecyclerView() {
        allOrders = new ArrayList<>();
        filteredOrders = new ArrayList<>();
        orderAdapter = new AdminOrderAdapter(filteredOrders);

        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        rvOrders.setAdapter(orderAdapter);

        orderAdapter.setOnOrderActionListener(new AdminOrderAdapter.OnOrderActionListener() {
            @Override
            public void onOrderClick(Order order) {
                Intent intent = new Intent(AdminOrdersActivity.this, AdminOrderDetailActivity.class);
                String orderId = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()) 
                    ? order.firebaseDocumentId 
                    : String.valueOf(order.id);
                intent.putExtra("order_id_string", orderId);
                startActivity(intent);
            }

            @Override
            public void onUpdateOrderStatus(Order order, String newStatus) {
                updateOrderStatus(order, newStatus);
            }
        });
    }
    
    private void setupStatusTabs() {
        tabAll.setOnClickListener(v -> filterOrders("ALL"));
        tabPending.setOnClickListener(v -> filterOrders("PENDING"));
        tabConfirmed.setOnClickListener(v -> filterOrders("CONFIRMED"));
        tabShipping.setOnClickListener(v -> filterOrders("SHIPPING"));
        tabDelivered.setOnClickListener(v -> filterOrders("DELIVERED"));
        tabCancelled.setOnClickListener(v -> filterOrders("CANCELLED"));
    }
    
    private void filterOrders(String status) {
        currentFilter = status;
        updateTabSelection();
        applyFilters();
    }
    

    private void applyFilters() {
        filteredOrders = new ArrayList<>();
        
        // Lọc theo trạng thái trước
        List<Order> statusFiltered = new ArrayList<>();
        if ("ALL".equals(currentFilter)) {
            statusFiltered = new ArrayList<>(allOrders);
        } else {
            for (Order order : allOrders) {
                if (currentFilter.equals(order.status)) {
                    statusFiltered.add(order);
                }
            }
        }
        
        // Sau đó lọc theo truy vấn tìm kiếm (số đơn hàng)
        if (TextUtils.isEmpty(searchQuery)) {
            filteredOrders = statusFiltered;
        } else {
            for (Order order : statusFiltered) {
                if (order.orderNumber != null && 
                    order.orderNumber.toUpperCase().contains(searchQuery.toUpperCase())) {
                    filteredOrders.add(order);
                }
            }
        }
        
        orderAdapter.updateOrders(filteredOrders);
        
        // Hiển thị thông báo nếu không có kết quả
        if (filteredOrders.isEmpty() && !TextUtils.isEmpty(searchQuery)) {
            showToast("Không tìm thấy đơn hàng với mã: " + searchQuery);
        }
    }
    
    private void updateTabSelection() {
        // Đặt lại tất cả các tab
        resetTabStyle(tabAll);
        resetTabStyle(tabPending);
        resetTabStyle(tabConfirmed);
        resetTabStyle(tabShipping);
        resetTabStyle(tabDelivered);
        resetTabStyle(tabCancelled);

        TextView selectedTab = null;
        switch (currentFilter) {
            case "ALL":
                selectedTab = tabAll;
                break;
            case "PENDING":
                selectedTab = tabPending;
                break;
            case "CONFIRMED":
                selectedTab = tabConfirmed;
                break;
            case "SHIPPING":
                selectedTab = tabShipping;
                break;
            case "DELIVERED":
                selectedTab = tabDelivered;
                break;
            case "CANCELLED":
                selectedTab = tabCancelled;
                break;
        }
        
        if (selectedTab != null) {
            selectedTab.setBackgroundResource(R.drawable.tab_selected);
            selectedTab.setTextColor(ContextCompat.getColor(this, android.R.color.white));
        }
    }
    
    private void resetTabStyle(TextView tab) {
        tab.setBackgroundResource(R.drawable.tab_unselected);
        tab.setTextColor(ContextCompat.getColor(this, android.R.color.darker_gray));
    }


    private void loadOrders() {
        firebaseRepository.getAllOrders(new FirebaseRepository.OrdersCallback() {
            @Override
            public void onSuccess(List<Order> loadedOrders) {
                allOrders = loadedOrders != null ? loadedOrders : new ArrayList<>();
                // Áp dụng bộ lọc và truy vấn tìm kiếm hiện tại
                applyFilters();
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminOrdersActivity", "Error loading orders: " + e.getMessage());
                allOrders = new ArrayList<>();
                filteredOrders = new ArrayList<>();
                orderAdapter.updateOrders(filteredOrders);
                showToast("Lỗi khi tải danh sách đơn hàng: " + e.getMessage());
            }
        });
    }

    private void updateOrderStatus(Order order, String newStatus) {
        String orderId = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()) 
            ? order.firebaseDocumentId 
            : String.valueOf(order.id);
        firebaseRepository.updateOrderStatus(orderId, newStatus, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                order.status = newStatus;

                if ("DELIVERED".equals(newStatus) && order.paymentMethod != null) {
                    String paymentMethod = order.paymentMethod.toUpperCase();
                    // COD: Thanh toán khi nhận hàng → khi hoàn thành nghĩa là đã thu tiền
                    if ("COD".equals(paymentMethod) && 
                        (order.paymentStatus == null || "UNPAID".equals(order.paymentStatus.toUpperCase()))) {
                        firebaseRepository.updatePaymentStatus(orderId, "PAID", new FirebaseRepository.VoidCallback() {
                            @Override
                            public void onSuccess() {
                                order.paymentStatus = "PAID";
                                android.util.Log.d("AdminOrdersActivity", "Auto-updated payment status to PAID for COD order");
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                android.util.Log.e("AdminOrdersActivity", "Error auto-updating payment status", e);
                            }
                        });
                    }
                }
                
                // Tạo thông báo cho cập nhật trạng thái đơn hàng
                if (order.userFirebaseDocumentId != null && !order.userFirebaseDocumentId.isEmpty() 
                    && order.orderNumber != null && !order.orderNumber.isEmpty()) {
                    com.example.ministore.utils.NotificationManager notificationManager = 
                        com.example.ministore.utils.NotificationManager.getInstance(AdminOrdersActivity.this);
                    notificationManager.createOrderStatusNotification(order.userFirebaseDocumentId, order.orderNumber, newStatus);
                }
                
                // Gửi email khi đơn hàng đã giao thành công
                if ("DELIVERED".equals(newStatus)) {
                    sendOrderDeliveredEmail(order);
                }

                loadOrders();
                showToast("Cập nhật trạng thái đơn hàng thành công!");
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminOrdersActivity", "Error updating order status: " + e.getMessage());
                showToast("Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        });
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.nav_dashboard) {
            navigateToActivity(AdminMainActivity.class);
        } else if (id == R.id.nav_products) {
            navigateToActivity(AdminProductsActivity.class);
        } else if (id == R.id.nav_categories) {
            navigateToActivity(AdminCategoriesActivity.class);
        } else if (id == R.id.nav_orders) {
            // Đã ở trang đơn hàng, không làm gì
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
    
    /**
     * Helper method để navigate đến activity
     */
    private void navigateToActivity(Class<?> activityClass) {
        Intent intent = new Intent(this, activityClass);
        startActivity(intent);
        finish(); // Đóng activity hiện tại
    }

    private void logout() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Gửi email đơn hàng đã giao thành công với đầy đủ thông tin
     */
    private void sendOrderDeliveredEmail(Order order) {
        if (order.userFirebaseDocumentId == null || order.userFirebaseDocumentId.isEmpty()) {
            android.util.Log.w("AdminOrdersActivity", "Cannot send email: No user Firebase doc ID");
            return;
        }

        if (order.orderNumber == null || order.orderNumber.isEmpty()) {
            android.util.Log.w("AdminOrdersActivity", "Cannot send email: No order number");
            return;
        }

        String orderId = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()) 
            ? order.firebaseDocumentId 
            : String.valueOf(order.id);

        // Load user info để lấy email
        firebaseRepository.getUserById(order.userFirebaseDocumentId, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount user) {
                if (user == null || user.email == null || user.email.isEmpty()) {
                    android.util.Log.w("AdminOrdersActivity", "Cannot send email: No user email");
                    return;
                }

                // Load order items
                firebaseRepository.getOrderItemsByOrderId(orderId, new FirebaseRepository.OrderItemsCallback() {
                    @Override
                    public void onSuccess(List<com.example.ministore.data.model.OrderItem> orderItems) {
                        // Load shipping address
                        com.example.ministore.data.model.Address shippingAddress = null;
                        if (order.shippingAddressId > 0) {
                            firebaseRepository.getAddressById(String.valueOf(order.shippingAddressId), 
                                new FirebaseRepository.AddressCallback() {
                                    @Override
                                    public void onSuccess(com.example.ministore.data.model.Address address) {
                                        sendEmailWithAllInfo(user, order, orderItems, address);
                                    }
                                    
                                    @Override
                                    public void onError(Exception e) {
                                        android.util.Log.e("AdminOrdersActivity", "Lỗi load address: " + e.getMessage());
                                        sendEmailWithAllInfo(user, order, orderItems, null);
                                    }
                                });
                        } else {
                            sendEmailWithAllInfo(user, order, orderItems, null);
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        android.util.Log.e("AdminOrdersActivity", "Lỗi load order items: " + e.getMessage());
                        sendEmailWithAllInfo(user, order, null, null);
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminOrdersActivity", "Lỗi load user info để gửi email: " + e.getMessage());
            }
        });
    }

    private void sendEmailWithAllInfo(UserAccount user, Order order, 
                                     List<com.example.ministore.data.model.OrderItem> orderItems,
                                     com.example.ministore.data.model.Address shippingAddress) {

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        String deliveryDate = sdf.format(new Date());

        if (orderItems != null && !orderItems.isEmpty()) {
            loadProductInfosForEmail(orderItems, (productInfos) -> {
                EmailService emailService = new EmailService();
                emailService.sendOrderDeliveredEmailDetailed(
                    user.email,
                    order.orderNumber,
                    deliveryDate,
                    order.status != null ? order.status : "DELIVERED",
                    order.paymentStatus != null ? order.paymentStatus : "PAID",
                    order.totalAmount,
                    order.paymentMethod != null ? order.paymentMethod : "COD",
                    shippingAddress,
                    orderItems,
                    productInfos,
                    new Callback() {
                        @Override
                        public void onFailure(Call call, IOException e) {
                            android.util.Log.e("AdminOrdersActivity", "Lỗi gửi email đơn hàng đã giao: " + e.getMessage());
                        }
                        @Override
                        public void onResponse(Call call, Response response) {
                            android.util.Log.d("AdminOrdersActivity", "Email đơn hàng đã giao đã được gửi");
                        }
                    }
                );
            });
        } else {
            // Gửi email không có chi tiết đơn hàng
            EmailService emailService = new EmailService();
            emailService.sendOrderDeliveredEmailDetailed(
                user.email,
                order.orderNumber,
                deliveryDate,
                order.status != null ? order.status : "DELIVERED",
                order.paymentStatus != null ? order.paymentStatus : "PAID",
                order.totalAmount,
                order.paymentMethod != null ? order.paymentMethod : "COD",
                shippingAddress,
                null,
                null,
                new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        android.util.Log.e("AdminOrdersActivity", "Lỗi gửi email đơn hàng đã giao: " + e.getMessage());
                    }
                    @Override
                    public void onResponse(Call call, Response response) {
                        android.util.Log.d("AdminOrdersActivity", "Email đơn hàng đã giao đã được gửi");
                    }
                }
            );
        }
    }

    /**
     * Load thông tin sản phẩm cho email
     */
    private void loadProductInfosForEmail(List<com.example.ministore.data.model.OrderItem> orderItems, 
                                          java.util.function.Consumer<List<EmailService.ProductInfo>> callback) {
        List<EmailService.ProductInfo> productInfos = new ArrayList<>();
        final int[] loadedCount = {0};
        final int totalCount = orderItems.size();

        if (totalCount == 0) {
            callback.accept(productInfos);
            return;
        }

        for (com.example.ministore.data.model.OrderItem item : orderItems) {
            String productId = item.productFirebaseDocumentId != null && !item.productFirebaseDocumentId.isEmpty()
                ? item.productFirebaseDocumentId
                : String.valueOf(item.productId);

            firebaseRepository.getProductById(productId, new FirebaseRepository.ProductCallback() {
                @Override
                public void onSuccess(com.example.ministore.data.model.Product product) {
                    synchronized (productInfos) {
                        productInfos.add(new EmailService.ProductInfo(
                            item.productId,
                            item.productFirebaseDocumentId,
                            product != null && product.name != null ? product.name : "Sản phẩm #" + item.productId
                        ));
                        loadedCount[0]++;
                        if (loadedCount[0] == totalCount) {
                            callback.accept(productInfos);
                        }
                    }
                }

                @Override
                public void onError(Exception e) {
                    synchronized (productInfos) {
                        productInfos.add(new EmailService.ProductInfo(
                            item.productId,
                            item.productFirebaseDocumentId,
                            "Sản phẩm #" + item.productId
                        ));
                        loadedCount[0]++;
                        if (loadedCount[0] == totalCount) {
                            callback.accept(productInfos);
                        }
                    }
                }
            });
        }
    }

    /**
     * Thiết lập xử lý nút back bằng OnBackPressedDispatcher
     */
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
