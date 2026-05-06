package com.example.ministore.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ministore.R;
import com.example.ministore.data.model.Order;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.data.model.Address;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.ui.customer.adapter.OrderDetailAdapter;
import java.util.ArrayList;
import java.util.List;


public class AdminOrderDetailActivity extends BaseActivity {

    private TextView tvOrderId;
    private TextView tvOrderDate;
    private TextView tvOrderStatus;
    private TextView tvOrderTotal;
    private TextView tvShippingAddress;
    private TextView tvPaymentMethod;
    private TextView tvPaymentStatus;
    private TextView tvCustomerName;
    private TextView tvCustomerPhone;
    private TextView tvCustomerEmail;
    private RecyclerView rvOrderItems;
    private FirebaseRepository firebaseRepository;
    private Order order;
    private List<OrderItem> orderItems;
    private OrderDetailAdapter orderItemAdapter;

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
        
        setContentView(R.layout.admin_activity_order_detail);

        initViews();
        setupToolbar();
        loadOrderData();
    }

    private void initViews() {
        tvOrderId = findViewById(R.id.tv_order_id);
        tvOrderDate = findViewById(R.id.tv_order_date);
        tvOrderStatus = findViewById(R.id.tv_order_status);
        tvOrderTotal = findViewById(R.id.tv_order_total);
        tvShippingAddress = findViewById(R.id.tv_shipping_address);
        tvPaymentMethod = findViewById(R.id.tv_payment_method);
        tvPaymentStatus = findViewById(R.id.tv_payment_status);
        tvCustomerName = findViewById(R.id.tv_customer_name);
        tvCustomerPhone = findViewById(R.id.tv_customer_phone);
        tvCustomerEmail = findViewById(R.id.tv_customer_email);
        rvOrderItems = findViewById(R.id.rv_order_items);

        firebaseRepository = FirebaseRepository.getInstance();
        
        // Setup RecyclerView for order items
        orderItems = new ArrayList<>();
        orderItemAdapter = new OrderDetailAdapter(orderItems, firebaseRepository);
        rvOrderItems.setLayoutManager(new LinearLayoutManager(this));
        rvOrderItems.setAdapter(orderItemAdapter);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Chi tiết đơn hàng");
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }
    
    private void loadShippingAddress(int addressId) {
        android.util.Log.d("AdminOrderDetailActivity", "Loading shipping address with ID: " + addressId);
        firebaseRepository.getAddressById(String.valueOf(addressId), new FirebaseRepository.AddressCallback() {
            @Override
            public void onSuccess(Address address) {
                if (address != null) {
                    StringBuilder addressText = new StringBuilder();
                    if (address.fullName != null && !address.fullName.isEmpty()) {
                        addressText.append(address.fullName);
                    }
                    if (address.phone != null && !address.phone.isEmpty()) {
                        if (addressText.length() > 0) addressText.append("\n");
                        addressText.append("SĐT: ").append(address.phone);
                    }
                    if (address.address != null && !address.address.isEmpty()) {
                        if (addressText.length() > 0) addressText.append("\n");
                        addressText.append(address.address);
                    }
                    if (address.ward != null && !address.ward.isEmpty()) {
                        if (addressText.length() > 0) addressText.append(", ");
                        addressText.append(address.ward);
                    }
                    if (address.district != null && !address.district.isEmpty()) {
                        if (addressText.length() > 0) addressText.append(", ");
                        addressText.append(address.district);
                    }
                    if (address.city != null && !address.city.isEmpty()) {
                        if (addressText.length() > 0) addressText.append(", ");
                        addressText.append(address.city);
                    }
                    tvShippingAddress.setText(addressText.toString());
                } else {
                    tvShippingAddress.setText("Không tìm thấy địa chỉ");
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminOrderDetailActivity", "Error loading address", e);
                tvShippingAddress.setText("Không thể tải địa chỉ");
            }
        });
    }
    
    private void loadCustomerInfo(String userFirebaseDocId) {
        if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
            tvCustomerName.setText("Không có thông tin");
            return;
        }
        
        firebaseRepository.getUserById(userFirebaseDocId, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount user) {
                if (user != null) {
                    tvCustomerName.setText(user.fullName != null ? user.fullName : "Không có tên");
                    tvCustomerPhone.setText(user.phone != null ? user.phone : "Không có SĐT");
                    tvCustomerEmail.setText(user.email != null ? user.email : "Không có email");
                } else {
                    tvCustomerName.setText("Không tìm thấy thông tin");
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminOrderDetailActivity", "Error loading customer info", e);
                tvCustomerName.setText("Không thể tải thông tin");
            }
        });
    }

    /**
     * Tải dữ liệu đơn hàng từ Firebase
     * Bao gồm: thông tin đơn hàng, địa chỉ giao hàng, thông tin khách hàng, danh sách sản phẩm
     */
    private void loadOrderData() {
        Intent intent = getIntent();
        String orderIdString = intent.getStringExtra("order_id_string");
        
        if (orderIdString == null || orderIdString.isEmpty()) {
            showToast("Không tìm thấy thông tin đơn hàng");
            finish();
            return;
        }

        // Show loading
        tvOrderId.setText("Đang tải...");
        tvOrderDate.setText("Đang tải...");
        tvOrderStatus.setText("Đang tải...");
        tvOrderTotal.setText("Đang tải...");
        tvShippingAddress.setText("Đang tải...");
        tvPaymentMethod.setText("Đang tải...");
        if (tvPaymentStatus != null) tvPaymentStatus.setText("Đang tải...");
        
        // Load order from Firebase
        firebaseRepository.getOrderById(orderIdString, new FirebaseRepository.OrderCallback() {
            @Override
            public void onSuccess(Order loadedOrder) {
                order = loadedOrder;
                
                // Display order information
                String orderDisplayId = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()) 
                    ? order.firebaseDocumentId 
                    : String.valueOf(order.id);
                tvOrderId.setText("Đơn hàng #" + order.orderNumber);
                tvOrderDate.setText(com.example.ministore.utils.CurrencyFormat.formatDate(order.orderDate));
                tvOrderStatus.setText(getStatusText(order.status));
                tvOrderTotal.setText(com.example.ministore.utils.CurrencyFormat.format(order.totalAmount));
                tvPaymentMethod.setText(getPaymentMethodText(order.paymentMethod));
                
                // Hiển thị trạng thái thanh toán
                if (tvPaymentStatus != null) {
                    String paymentStatusText = getPaymentStatusText(order.paymentStatus);
                    int paymentStatusColor = getPaymentStatusColor(order.paymentStatus);
                    tvPaymentStatus.setText(paymentStatusText);
                    tvPaymentStatus.setTextColor(paymentStatusColor);
                }
                
                // Load shipping address details
                if (order.shippingAddressId > 0) {
                    loadShippingAddress(order.shippingAddressId);
                } else {
                    tvShippingAddress.setText("Chưa có địa chỉ giao hàng");
                }
                
                // Load customer info
                if (order.userFirebaseDocumentId != null && !order.userFirebaseDocumentId.isEmpty()) {
                    loadCustomerInfo(order.userFirebaseDocumentId);
                } else {
                    tvCustomerName.setText("Không có thông tin khách hàng");
                }
                
                // Load order items
                String orderIdForItems = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()) 
                    ? order.firebaseDocumentId 
                    : orderIdString;
                loadOrderItems(orderIdForItems);
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminOrderDetailActivity", "Error loading order", e);
                showToast("Lỗi khi tải thông tin đơn hàng: " + e.getMessage());
                finish();
            }
        });
    }
    
    private void loadOrderItems(String orderId) {
        firebaseRepository.getOrderItemsByOrderId(orderId, new FirebaseRepository.OrderItemsCallback() {
            @Override
            public void onSuccess(List<OrderItem> items) {
                orderItems = items != null ? items : new ArrayList<>();
                // Create new adapter with updated items
                orderItemAdapter = new OrderDetailAdapter(orderItems, firebaseRepository);
                rvOrderItems.setAdapter(orderItemAdapter);
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminOrderDetailActivity", "Error loading order items", e);
                orderItems = new ArrayList<>();
                orderItemAdapter = new OrderDetailAdapter(orderItems, firebaseRepository);
                rvOrderItems.setAdapter(orderItemAdapter);
            }
        });
    }

    private String getStatusText(String status) {
        if (status == null || status.isEmpty()) {
            return "Đang xử lý";
        }
        
        switch (status.toUpperCase()) {
            case "PENDING":
                return "Chờ xác nhận";
            case "CONFIRMED":
                return "Đã xác nhận";
            case "SHIPPING":
                return "Đang giao hàng";
            case "DELIVERED":
                return "Đã giao hàng";
            case "CANCELLED":
                return "Đã hủy";
            default:
                return status;
        }
    }

    private String getPaymentMethodText(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isEmpty()) {
            return "Chưa xác định";
        }
        
        switch (paymentMethod.toUpperCase()) {
            case "COD":
                return "Thanh toán khi nhận hàng (COD)";
            case "BANK":
                return "Chuyển khoản ngân hàng";
            case "EWALLET":
                return "Ví điện tử";
            case "VNPAY":
                return "VNPay";
            default:
                return paymentMethod;
        }
    }
    
    private String getPaymentStatusText(String paymentStatus) {
        if (paymentStatus == null || paymentStatus.isEmpty()) {
            return "Chưa xác định";
        }
        
        switch (paymentStatus.toUpperCase()) {
            case "PAID":
                return "Đã thanh toán";
            case "UNPAID":
                return "Chưa thanh toán";
            default:
                return "Chưa xác định";
        }
    }
    
    private int getPaymentStatusColor(String paymentStatus) {
        if (paymentStatus == null || paymentStatus.isEmpty()) {
            return getResources().getColor(android.R.color.darker_gray);
        }
        
        switch (paymentStatus.toUpperCase()) {
            case "PAID":
                return getResources().getColor(R.color.color_text); // Green
            case "UNPAID":
                return getResources().getColor(R.color.danger); // Red
            default:
                return getResources().getColor(android.R.color.darker_gray);
        }
    }
}

