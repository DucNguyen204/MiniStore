package com.example.ministore.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ministore.R;
import com.example.ministore.data.model.Address;
import com.example.ministore.data.model.Order;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.customer.adapter.AddressAdapter;
import com.example.ministore.ui.customer.adapter.CheckoutItemAdapter;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.ui.auth.LoginActivity;
import com.example.ministore.ui.customer.OrderDetailActivity;
import com.example.ministore.ui.customer.OrderHistoryActivity;
import com.example.ministore.utils.CartManager;
import com.example.ministore.utils.CurrencyFormat;
import com.example.ministore.utils.NotificationManager;
import com.example.ministore.utils.VNPayHelper;
import com.example.ministore.utils.EmailService;
import com.example.ministore.utils.Validators;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.model.Product;
import com.google.firebase.firestore.ListenerRegistration;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONObject;

/**
 * Activity xử lý thanh toán đơn hàng
 * Chức năng: chọn địa chỉ giao hàng, phương thức thanh toán (COD/VNPay), tạo đơn hàng
 * Hỗ trợ 2 phương thức thanh toán:
 * - COD: Tạo đơn và xác nhận ngay
 * - VNPay: Tạo đơn, mở WebView thanh toán, giám sát trạng thái thanh toán
 * Tự động xóa đơn hàng pending nếu thanh toán thất bại hoặc người dùng quay lại
 */
public class CheckoutActivity extends BaseActivity {

    private TextView tvTotalAmount;
    private TextView tvFinalAmount;
    private Button btnPayNow;
    private Toolbar toolbar;
    private NotificationManager notificationManager;
    private CartManager cartManager;
    private FirebaseRepository firebaseRepository;
    
    // Phương thức thanh toán
    private RadioButton rbCod;
    private RadioButton rbVnpay;
    
    // Mã yêu cầu
    private static final int REQUEST_CODE_VNPAY = 1001;

    // URL backend VNPay (10.0.2.2 dùng cho Android emulator để kết nối với máy host)
    private static final String VNPAY_BACKEND_BASE_URL = "http://10.0.2.2:8080";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");
    private final OkHttpClient httpClient = new OkHttpClient();
    
    // Các sản phẩm thanh toán
    private RecyclerView rvCheckoutItems;
    private CheckoutItemAdapter checkoutItemAdapter;
    private List<OrderItem> checkoutItems;
    private double totalAmount = 0;
    
    // Địa chỉ giao hàng
    private RecyclerView rvAddresses;
    private TextView tvNoAddress;
    private android.widget.ImageButton btnAddAddress;
    private AddressAdapter addressAdapter;
    private List<Address> addresses;
    private Address selectedAddress;
    
    // Giám sát thanh toán (Tùy chọn 2: Polling + Realtime Listener)
    private ListenerRegistration orderStatusListener; // Realtime Listener (Khuyến nghị)
    private Handler pollingHandler; // Dùng cho tùy chọn Polling
    private Runnable pollingRunnable;
    private boolean isPolling = false;
    private static final long POLLING_INTERVAL = 5000; // Khoảng thời gian polling: 5 giây
    private static final long MAX_POLLING_TIME = 300000; // Thời gian tối đa polling: 5 phút
    private long pollingStartTime = 0;
    private String currentOrderId = null; // Lưu orderId đang chờ thanh toán (cho VNPay)
    private String currentTxnRef = null; // Lưu txnRef từ VNPay backend để xác minh trạng thái
    private String pendingOrderId = null; // Lưu orderId đang được tạo (cho cả COD và VNPay) - sẽ xóa nếu user quay lại

    @Override
    protected void setupUI() {
        // Kiểm tra người dùng đã đăng nhập chưa
        if (!isLoggedIn()) {
            // Người dùng chưa đăng nhập, chuyển hướng đến trang đăng nhập
            showToast("Vui lòng đăng nhập để thanh toán");
            Intent loginIntent = new Intent(this, LoginActivity.class);
            startActivity(loginIntent);
            finish();
            return;
        }
        
        setContentView(R.layout.customer_activity_checkout);

        initViews();
        setupClickListeners();
        loadData();
    }

    private void initViews() {
        tvTotalAmount = findViewById(R.id.tv_total_amount);
        tvFinalAmount = findViewById(R.id.tv_final_amount);
        btnPayNow = findViewById(R.id.btn_pay_now);
        toolbar = findViewById(R.id.toolbar);
        
        // Phương thức thanh toán
        rbCod = findViewById(R.id.rb_cod);
        rbVnpay = findViewById(R.id.rb_vnpay);
        
        // Các sản phẩm thanh toán
        rvCheckoutItems = findViewById(R.id.rv_checkout_items);
        
        // Địa chỉ giao hàng
        rvAddresses = findViewById(R.id.rv_addresses);
        tvNoAddress = findViewById(R.id.tv_no_address);
        btnAddAddress = findViewById(R.id.btn_add_address);
        addresses = new ArrayList<>();
        addressAdapter = new AddressAdapter(addresses);
        rvAddresses.setLayoutManager(new LinearLayoutManager(this));
        rvAddresses.setAdapter(addressAdapter);
        
        // Thiết lập toolbar
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Thanh toán");
        }
        
        // Khởi tạo các manager
        notificationManager = NotificationManager.getInstance(this);
        cartManager = CartManager.getInstance(this);
        firebaseRepository = FirebaseRepository.getInstance();
        // Lưu ý: sessionManager đã có sẵn từ BaseActivity
        
        // Khởi tạo giỏ hàng cho người dùng hiện tại
        int userId = getCurrentUserId();
        if (userId > 0) {
            cartManager.initializeForUser(userId);
        }
        
        // Thiết lập RecyclerView
        checkoutItems = new ArrayList<>();
        checkoutItemAdapter = new CheckoutItemAdapter(checkoutItems);
        rvCheckoutItems.setLayoutManager(new LinearLayoutManager(this));
        rvCheckoutItems.setAdapter(checkoutItemAdapter);
    }

    private void setupClickListeners() {
        btnPayNow.setOnClickListener(v -> processPayment());
        
        // Chọn phương thức thanh toán
        rbCod.setOnClickListener(v -> selectPaymentMethod("COD"));
        if (rbVnpay != null) {
            rbVnpay.setOnClickListener(v -> selectPaymentMethod("VNPAY"));
        }
        
        // Nút thêm địa chỉ mới
        btnAddAddress.setOnClickListener(v -> showAddAddressDialog());
        
        // Listener chọn địa chỉ
        addressAdapter.setOnAddressSelectedListener((address, position) -> {
            selectedAddress = address;
            android.util.Log.d("CheckoutActivity", "Address selected: " + address.fullName);
        });
    }

    private void loadData() {
        // Kiểm tra xem đây là từ "Mua ngay" hay "Giỏ hàng"
        Intent intent = getIntent();
        boolean isSingleProduct = intent.getBooleanExtra("is_single_product", false);
        
        if (isSingleProduct) {
            // Tải sản phẩm đơn lẻ từ Mua ngay
            loadSingleProduct(intent);
        } else {
            // Tải các sản phẩm từ giỏ hàng
            loadCartItems();
        }
        
        loadAddresses();
        updateTotalAmount();
    }
    
    /**
     * Tải danh sách địa chỉ của người dùng hiện tại
     * Hiển thị tất cả địa chỉ, tự động chọn địa chỉ mặc định nếu có
     */
    private void loadAddresses() {
        int userId = getCurrentUserId();
        
        if (userId <= 0) {
            android.util.Log.w("CheckoutActivity", "Cannot load addresses: Invalid userId");
            showNoAddress();
            return;
        }

        String userIdentifier = String.valueOf(userId);
        
        firebaseRepository.getAddressesByUser(userIdentifier, new FirebaseRepository.AddressesCallback() {
            @Override
            public void onSuccess(List<Address> addressList) {
                try {
                    addresses = addressList != null ? addressList : new ArrayList<>();
                    
                    if (addresses.isEmpty()) {
                        showNoAddress();
                    } else {
                        // Hiển thị tất cả địa chỉ
                        addressAdapter.updateAddresses(addresses);
                        
                        // Tự động chọn địa chỉ mặc định nếu có, nếu không thì chọn địa chỉ đầu tiên
                        Address addressToSelect = null;
                        for (Address addr : addresses) {
                            if (addr != null && addr.isDefault) {
                                addressToSelect = addr;
                                break;
                            }
                        }
                        // Nếu không có địa chỉ mặc định, chọn địa chỉ đầu tiên
                        if (addressToSelect == null && !addresses.isEmpty()) {
                            addressToSelect = addresses.get(0);
                        }
                        
                        if (addressToSelect != null) {
                            addressAdapter.setSelectedAddress(addressToSelect);
                            selectedAddress = addressToSelect;
                            hideNoAddress();
                            android.util.Log.d("CheckoutActivity", "Selected address: " + addressToSelect.fullName);
                        } else {
                            hideNoAddress();
                        }
                    }
                } catch (Exception e) {
                    android.util.Log.e("CheckoutActivity", "Error processing addresses", e);
                    showNoAddress();
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("CheckoutActivity", "Error loading addresses", e);
                showNoAddress();
            }
        });
    }
    
    private void showNoAddress() {
        tvNoAddress.setVisibility(View.VISIBLE);
        rvAddresses.setVisibility(View.GONE);
    }
    
    private void hideNoAddress() {
        tvNoAddress.setVisibility(View.GONE);
        rvAddresses.setVisibility(View.VISIBLE);
    }
    
    /**
     * Hiển thị dialog để thêm địa chỉ mới
     */
    private void showAddAddressDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_address, null);

        com.google.android.material.textfield.TextInputEditText etFullName = dialogView.findViewById(R.id.et_full_name);
        com.google.android.material.textfield.TextInputEditText etPhone = dialogView.findViewById(R.id.et_phone);
        com.google.android.material.textfield.TextInputEditText etAddress = dialogView.findViewById(R.id.et_address);
        com.google.android.material.textfield.TextInputEditText etCity = dialogView.findViewById(R.id.et_city);
        com.google.android.material.textfield.TextInputEditText etDistrict = dialogView.findViewById(R.id.et_district);
        com.google.android.material.textfield.TextInputEditText etWard = dialogView.findViewById(R.id.et_ward);
        com.google.android.material.textfield.TextInputEditText etNote = dialogView.findViewById(R.id.et_note);
        Button btnCancel = dialogView.findViewById(R.id.btn_cancel);
        Button btnSave = dialogView.findViewById(R.id.btn_save);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            // Lấy dữ liệu từ form
            String fullName = etFullName.getText() != null ? etFullName.getText().toString().trim() : "";
            String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
            String address = etAddress.getText() != null ? etAddress.getText().toString().trim() : "";
            String city = etCity.getText() != null ? etCity.getText().toString().trim() : "";
            String district = etDistrict.getText() != null ? etDistrict.getText().toString().trim() : "";
            String ward = etWard.getText() != null ? etWard.getText().toString().trim() : "";
            String note = etNote.getText() != null ? etNote.getText().toString().trim() : "";
            
            // Validate
            if (fullName.isEmpty()) {
                showToast("Vui lòng nhập họ tên");
                return;
            }
            if (phone.isEmpty()) {
                showToast("Vui lòng nhập số điện thoại");
                return;
            }
            if (!Validators.isValidPhoneNumber(phone)) {
                showToast("Số điện thoại không hợp lệ");
                return;
            }
            if (address.isEmpty()) {
                showToast("Vui lòng nhập địa chỉ chi tiết");
                return;
            }
            if (city.isEmpty()) {
                showToast("Vui lòng nhập thành phố/tỉnh");
                return;
            }
            if (district.isEmpty()) {
                showToast("Vui lòng nhập quận/huyện");
                return;
            }
            if (ward.isEmpty()) {
                showToast("Vui lòng nhập phường/xã");
                return;
            }
            
            // Tạo đối tượng Address
            Address newAddress = new Address();
            newAddress.fullName = fullName;
            newAddress.phone = phone;
            newAddress.address = address;
            newAddress.city = city;
            newAddress.district = district;
            newAddress.ward = ward;

            if (!note.isEmpty()) {
                newAddress.address = address + " (" + note + ")";
            }
            newAddress.isDefault = false; // Địa chỉ mới không phải mặc định
            
            // Lưu vào Firebase
            int userId = getCurrentUserId();
            if (userId <= 0) {
                showToast("Lỗi: Không xác định được người dùng");
                return;
            }
            
            // Disable button để tránh double click
            btnSave.setEnabled(false);
            btnSave.setText("Đang lưu...");
            
            firebaseRepository.insertAddress(userId, newAddress, new FirebaseRepository.StringCallback() {
                @Override
                public void onSuccess(String firebaseDocId) {
                    android.util.Log.d("CheckoutActivity", "Address created successfully: " + firebaseDocId);
                    newAddress.firebaseDocumentId = firebaseDocId;
                    
                    // Đóng dialog
                    dialog.dismiss();
                    
                    // Reload danh sách địa chỉ
                    loadAddresses();
                    
                    // Tự động chọn địa chỉ vừa thêm
                    selectedAddress = newAddress;
                    addressAdapter.setSelectedAddress(newAddress);
                    
                    showToast("Đã thêm địa chỉ mới");
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("CheckoutActivity", "Error creating address", e);
                    btnSave.setEnabled(true);
                    btnSave.setText("Lưu");
                    showToast("Lỗi khi thêm địa chỉ: " + e.getMessage());
                }
            });
        });
        
        dialog.show();
    }
    
    private void loadSingleProduct(Intent intent) {
        OrderItem item = new OrderItem();
        item.productId = intent.getIntExtra("product_id", 0);
        item.productFirebaseDocumentId = intent.getStringExtra("product_firebase_doc_id"); // Lấy ID document Firebase
        item.quantity = intent.getIntExtra("quantity", 1);
        item.unitPrice = intent.getDoubleExtra("product_price", 0);
        item.totalPrice = intent.getDoubleExtra("total_amount", 0);
        
        // Lấy và đặt kích thước và màu sắc
        String selectedSize = intent.getStringExtra("selected_size");
        String selectedColor = intent.getStringExtra("selected_color");
        item.size = selectedSize != null ? selectedSize : "M"; // Kích thước mặc định
        item.color = selectedColor != null ? selectedColor : "Đen"; // Màu mặc định
        
        checkoutItems.clear();
        checkoutItems.add(item);
        checkoutItemAdapter.updateCheckoutItems(checkoutItems);
        
        // Truyền thông tin kích thước và màu sắc cho adapter để hiển thị
        checkoutItemAdapter.setProductVariantInfo(item.productId, item.size, item.color);
    }
    
    private void loadCartItems() {
        checkoutItems = cartManager.getCartItems();
        checkoutItemAdapter.updateCheckoutItems(checkoutItems);
        // Lưu ý: Kích thước và màu sắc đã có trong OrderItem, adapter sẽ đọc từ item.size và item.color
    }
    
    private void updateTotalAmount() {
        totalAmount = 0;
        for (OrderItem item : checkoutItems) {
            totalAmount += item.totalPrice;
        }
        
        tvTotalAmount.setText(CurrencyFormat.format(totalAmount));
        tvFinalAmount.setText(CurrencyFormat.format(totalAmount));
    }
    
    private void selectPaymentMethod(String method) {
        // Bỏ chọn tất cả các radio button
        rbCod.setChecked(false);
        if (rbVnpay != null) {
            rbVnpay.setChecked(false);
        }
        
        // Kiểm tra phương thức đã chọn
        switch (method) {
            case "COD":
                rbCod.setChecked(true);
                break;
            case "VNPAY":
                if (rbVnpay != null) {
                    rbVnpay.setChecked(true);
                }
                break;
        }
    }

    /**
     * Xử lý thanh toán - Tách logic theo phương thức thanh toán
     */
    private void processPayment() {
        // Vô hiệu hóa nút
        btnPayNow.setEnabled(false);
        btnPayNow.setText("Đang xử lý...");
        
        // Lấy ID người dùng hiện tại
        int userId = getCurrentUserId();
        if (userId == -1) {
            btnPayNow.setEnabled(true);
            btnPayNow.setText("Thanh toán ngay");
            showToast("Vui lòng đăng nhập");
            return;
        }
        
        // Lấy phương thức thanh toán đã chọn
        String paymentMethod = "COD";
        if (rbVnpay != null && rbVnpay.isChecked()) {
            paymentMethod = "VNPAY";
            // Tạo đơn và mở VNPay WebView
            createOrderAndOpenVNPay(paymentMethod);
            return;
        } else {
            // COD - Tạo đơn và hoàn tất ngay
            createOrderAndComplete(paymentMethod);
        }
    }
    
    /**
     * Tạo đơn hàng và hoàn tất ngay (cho COD)
     * Status: PENDING (chờ xử lý)
     * PaymentStatus: UNPAID (chưa thanh toán)
     */
    private void createOrderAndComplete(String paymentMethod) {
        String orderNumber = "ORD" + (10000 + new Random().nextInt(90000));
        Order order = createOrderObject(orderNumber, paymentMethod, "PENDING");
        List<OrderItem> orderItems = prepareOrderItems();
        
        // Reset pendingOrderId trước khi tạo đơn mới
        pendingOrderId = null;
        
        firebaseRepository.createOrder(order, orderItems, new FirebaseRepository.StringCallback() {
            @Override
            public void onSuccess(String orderId) {
                android.util.Log.d("CheckoutActivity", "COD Order created: " + orderId);
                
                // Lưu orderId để có thể xóa nếu user quay lại
                pendingOrderId = orderId;
                
                // Kiểm tra activity còn alive không
                if (isFinishing() || isDestroyed()) {
                    // Activity đã bị destroy, xóa đơn hàng
                    firebaseRepository.deleteOrderIfPending(orderId, new FirebaseRepository.VoidCallback() {
                        @Override
                        public void onSuccess() {
                            android.util.Log.d("CheckoutActivity", "Pending COD order deleted because activity was destroyed");
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            android.util.Log.e("CheckoutActivity", "Error deleting pending COD order", e);
                        }
                    });
                    return;
                }
                

                pendingOrderId = null;
                
                // Tạo thông báo
                String userFirebaseDocId = getCurrentUserFirebaseDocId();
                if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
                    notificationManager.createOrderPlacedNotification(userFirebaseDocId, orderNumber);
                }
                
                // Gửi email xác nhận đơn hàng
                sendOrderConfirmationEmail(order, orderItems, orderId);
                
                // Clear cart
                Intent intent = getIntent();
                boolean isSingleProduct = intent.getBooleanExtra("is_single_product", false);
                if (!isSingleProduct) {
                    cartManager.clearCart();
                }
                
                // Hiển thị thành công
                showSuccessDialog(orderId, orderNumber, "Đã đặt hàng thành công!");
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("CheckoutActivity", "Error creating COD order", e);
                pendingOrderId = null; // Reset nếu lỗi
                btnPayNow.setEnabled(true);
                btnPayNow.setText("Thanh toán ngay");
                showToast("Lỗi khi đặt hàng: " + e.getMessage());
            }
        });
    }
    

    private Order createOrderObject(String orderNumber, String paymentMethod, String status) {
        Order order = new Order();
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
            order.userFirebaseDocumentId = userFirebaseDocId;
        }
        order.userId = getCurrentUserId();
        order.orderNumber = orderNumber;
        order.totalAmount = totalAmount;
        order.paymentMethod = paymentMethod;
        order.status = status;
        // Tất cả phương thức thanh toán đều bắt đầu với UNPAID
        order.paymentStatus = "UNPAID";

        if (selectedAddress != null && selectedAddress.id > 0) {
            order.shippingAddressId = selectedAddress.id;
            android.util.Log.d("CheckoutActivity", "Shipping address ID set: " + selectedAddress.id);
        } else {
            order.shippingAddressId = 0;
            android.util.Log.w("CheckoutActivity", "No valid address selected, shippingAddressId = 0");
        }
        
        order.orderDate = System.currentTimeMillis();
        order.createdAt = System.currentTimeMillis();
        order.updatedAt = System.currentTimeMillis();
        return order;
    }
    
    /**
     * Sao chép thông tin từ các mục trong giỏ hàng để tạo đơn hàng
     */
    private List<OrderItem> prepareOrderItems() {
        List<OrderItem> orderItems = new ArrayList<>();
        for (OrderItem item : checkoutItems) {
            OrderItem orderItem = new OrderItem();
            orderItem.productId = item.productId;
            orderItem.productFirebaseDocumentId = item.productFirebaseDocumentId;
            orderItem.quantity = item.quantity;
            orderItem.unitPrice = item.unitPrice;
            orderItem.totalPrice = item.totalPrice;
            orderItem.size = item.size;
            orderItem.color = item.color;
            orderItem.createdAt = System.currentTimeMillis();
            orderItems.add(orderItem);
        }
        return orderItems;
    }
    
    /**
     * Tự động nhận thay đổi từ Firebase
     */
    private void startRealtimeListener(String orderId, String orderNumber, Order order) {
        android.util.Log.d("CheckoutActivity", "Starting Realtime Listener for order: " + orderId);
        
        orderStatusListener = firebaseRepository.listenToOrderStatus(orderId, new FirebaseRepository.OrderStatusListener() {
            @Override
            public void onStatusChanged(Order updatedOrder) {
                String paymentStatus = updatedOrder.paymentStatus;
                String orderStatus = updatedOrder.status;
                android.util.Log.d("CheckoutActivity", "Order payment status changed: " + paymentStatus + ", order status: " + orderStatus);

                if ("PAID".equals(paymentStatus)) {
                    stopPaymentMonitoring();
                    handlePaymentSuccess(orderId, orderNumber, updatedOrder);
                }
                // Nếu đơn bị hủy
                else if ("CANCELLED".equals(orderStatus)) {
                    stopPaymentMonitoring();
                    showToast("Đơn hàng đã bị hủy.");
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("CheckoutActivity", "Error in Realtime Listener", e);
            }
        });
    }
    
    /**
    * Polling - Kiểm tra định kỳ (mỗi 5 giây)
    */
    private void startPolling(String orderId, String orderNumber, Order order) {
        if (isPolling) {
            return;
        }
        
        isPolling = true;
        pollingStartTime = System.currentTimeMillis();
        pollingHandler = new Handler(Looper.getMainLooper());
        
        pollingRunnable = new Runnable() {
            @Override
            public void run() {
                // Kiểm tra timeout (5 phút)
                long elapsed = System.currentTimeMillis() - pollingStartTime;
                if (elapsed > MAX_POLLING_TIME) {
                    stopPaymentMonitoring();
                    showToast("Hết thời gian chờ thanh toán. Vui lòng kiểm tra lại sau.");
                    return;
                }
                
                // Kiểm tra status
                checkPaymentStatus(orderId, orderNumber);

                if (isPolling) {
                    pollingHandler.postDelayed(this, POLLING_INTERVAL);
                }
            }
        };
        
        // Bắt đầu polling
        pollingHandler.post(pollingRunnable);
    }
    
    /**
     * Kiểm tra trạng thái thanh toán
     */
    private void checkPaymentStatus(String orderId, String orderNumber) {
        firebaseRepository.getOrderById(orderId, new FirebaseRepository.OrderCallback() {
            @Override
            public void onSuccess(Order order) {
                if (order == null) {
                    return;
                }
                
                String paymentStatus = order.paymentStatus;
                String orderStatus = order.status;
                
                // Kiểm tra trạng thái thanh toán (sử dụng paymentStatus)
                if ("PAID".equals(paymentStatus)) {
                    stopPaymentMonitoring();
                    handlePaymentSuccess(orderId, orderNumber, order);
                } else if ("CANCELLED".equals(orderStatus)) {
                    stopPaymentMonitoring();
                    showToast("Đơn hàng đã bị hủy.");
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("CheckoutActivity", "Error checking payment status", e);
            }
        });
    }
    
    /**
     * Dừng monitoring thanh toán
     */
    private void stopPaymentMonitoring() {
        // Dừng Realtime Listener
        if (orderStatusListener != null) {
            orderStatusListener.remove();
            orderStatusListener = null;
            android.util.Log.d("CheckoutActivity", "Realtime Listener stopped");
        }
        
        // Dừng Polling
        isPolling = false;
        if (pollingHandler != null && pollingRunnable != null) {
            pollingHandler.removeCallbacks(pollingRunnable);
        }
        
        currentOrderId = null;
    }
    
    /**
     * Xử lý khi thanh toán thành công
     */
    private void handlePaymentSuccess(String orderId, String orderNumber, Order order) {
        android.util.Log.d("CheckoutActivity", "Payment successful: " + orderNumber);
        
        // Clear pendingOrderId vì thanh toán đã thành công
        if (pendingOrderId != null && pendingOrderId.equals(orderId)) {
            pendingOrderId = null;
        }
        
        // Tạo thông báo
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
            notificationManager.createPaymentNotification(userFirebaseDocId, orderNumber, order.totalAmount);
            notificationManager.createOrderPlacedNotification(userFirebaseDocId, orderNumber);
        }
        
        // Load order items để gửi email thanh toán thành công
        firebaseRepository.getOrderItemsByOrderId(orderId, new FirebaseRepository.OrderItemsCallback() {
            @Override
            public void onSuccess(List<OrderItem> orderItems) {
                // Gửi email thanh toán thành công với chi tiết đơn hàng
                sendPaymentSuccessEmail(order, orderNumber, orderItems);
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("CheckoutActivity", "Lỗi load order items để gửi email: " + e.getMessage());
                // Vẫn gửi email nhưng không có chi tiết đơn hàng
                sendPaymentSuccessEmail(order, orderNumber, null);
            }
        });
        
        // Clear cart
        Intent intent = getIntent();
        boolean isSingleProduct = intent.getBooleanExtra("is_single_product", false);
        if (!isSingleProduct) {
            cartManager.clearCart();
        }
        
        // Hiển thị dialog thành công
        showSuccessDialog(orderId, orderNumber, "Thanh toán thành công!");
    }
    
    /**
     * Xác nhận thanh toán thủ công
     */
    private void confirmPaymentManually(String orderId, String orderNumber, Order order) {
        new AlertDialog.Builder(this)
            .setTitle("Xác nhận thanh toán")
            .setMessage("Bạn đã chuyển khoản thành công?\n\n" +
                       "Mã đơn hàng: " + orderNumber + "\n" +
                       "Số tiền: " + CurrencyFormat.format(order.totalAmount))
            .setPositiveButton("Đã thanh toán", (dialog, which) -> {
                // Cập nhật trạng thái thanh toán
                firebaseRepository.updatePaymentStatus(orderId, "PAID", new FirebaseRepository.VoidCallback() {
                    @Override
                    public void onSuccess() {
                        handlePaymentSuccess(orderId, orderNumber, order);
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        showToast("Lỗi khi cập nhật trạng thái thanh toán: " + e.getMessage());
                    }
                });
            })
            .setNegativeButton("Hủy", null)
            .show();
    }
    
    /**
     * Tạo đơn hàng và mở VNPay WebView để thanh toán
     * Đơn hàng được tạo với status PENDING, sau đó mở WebView để thanh toán
     * Nếu thanh toán thất bại hoặc người dùng quay lại, đơn hàng sẽ bị xóa
     * paymentMethod Phương thức thanh toán (VNPAY)
     */
    private void createOrderAndOpenVNPay(String paymentMethod) {
        String orderNumber = "ORD" + (10000 + new Random().nextInt(90000));
        Order order = createOrderObject(orderNumber, paymentMethod, "PENDING");
        List<OrderItem> orderItems = prepareOrderItems();
        
        // Reset pendingOrderId trước khi tạo đơn mới
        pendingOrderId = null;
        
        firebaseRepository.createOrder(order, orderItems, new FirebaseRepository.StringCallback() {
            @Override
            public void onSuccess(String orderId) {
                android.util.Log.d("CheckoutActivity", "VNPay Order created: " + orderId + ", OrderNumber: " + orderNumber);

                if (isFinishing() || isDestroyed()) {
                    // Activity đã bị destroy, xóa đơn hàng
                    firebaseRepository.deleteOrderIfPending(orderId, new FirebaseRepository.VoidCallback() {
                        @Override
                        public void onSuccess() {
                            android.util.Log.d("CheckoutActivity", "Pending VNPay order deleted because activity was destroyed");
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            android.util.Log.e("CheckoutActivity", "Error deleting pending VNPay order", e);
                        }
                    });
                    return;
                }
                
                // Khôi phục trạng thái nút thanh toán
                btnPayNow.setEnabled(true);
                btnPayNow.setText("Thanh toán ngay");
                
                // Lưu orderId để xử lý sau
                currentOrderId = orderId;
                pendingOrderId = orderId;
                
                // Gọi backend để lấy payment URL
                getVNPayPaymentUrl(orderId, orderNumber, order, (paymentUrl) -> {
                    if (isFinishing() || isDestroyed()) {
                        // Activity đã bị destroy trong khi chờ payment URL
                        firebaseRepository.deleteOrderIfPending(orderId, new FirebaseRepository.VoidCallback() {
                            @Override
                            public void onSuccess() {
                                android.util.Log.d("CheckoutActivity", "Pending VNPay order deleted because activity was destroyed while getting payment URL");
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                android.util.Log.e("CheckoutActivity", "Error deleting pending VNPay order", e);
                            }
                        });
                        return;
                    }
                    
                    if (paymentUrl != null && !paymentUrl.isEmpty()) {
                        // Mở WebView VNPay để thanh toán
                        VNPayHelper.openPayment(CheckoutActivity.this, paymentUrl, orderId, orderNumber, REQUEST_CODE_VNPAY);
                    } else {
                        // Không lấy được payment URL - xóa đơn hàng đã tạo
                        showToast("Lỗi: Không thể tạo URL thanh toán VNPay");
                        android.util.Log.e("CheckoutActivity", "Payment URL is null or empty, deleting order: " + orderId);
                        deletePendingOrderIfExists(orderId);
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("CheckoutActivity", "Error creating VNPay order", e);
                pendingOrderId = null; // Reset nếu lỗi
                btnPayNow.setEnabled(true);
                btnPayNow.setText("Thanh toán ngay");
                showToast("Lỗi khi tạo đơn hàng: " + e.getMessage());
            }
        });
    }
    
    /**
     * Gọi backend API để lấy VNPay payment URL.
     */
    private void getVNPayPaymentUrl(String orderId, String orderNumber, Order order, 
                                    VNPayPaymentUrlCallback callback) {
        String apiUrl = VNPAY_BACKEND_BASE_URL + "/api/payments/vnpay/create";
        long amountVnd = Math.round(order.totalAmount); // số nguyên VND

        try {
            JSONObject payload = new JSONObject();
            payload.put("amount", amountVnd);
            payload.put("orderInfo", "Don hang " + orderNumber);
            payload.put("orderType", "other");

            RequestBody body = RequestBody.create(payload.toString(), JSON_MEDIA_TYPE);
            Request request = new Request.Builder()
                    .url(apiUrl)
                    .post(body)
                    .build();

            httpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    android.util.Log.e("CheckoutActivity", "VNPay create call failed", e);
                    runOnUiThread(() -> {
                        showToast("Không thể tạo URL thanh toán VNPay: " + e.getMessage());
                        // Xóa đơn hàng vì không lấy được payment URL
                        deletePendingOrderIfExists(orderId);
                    });
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (!response.isSuccessful()) {
                        android.util.Log.e("CheckoutActivity", "VNPay create call error: " + response.code());
                        runOnUiThread(() -> {
                            showToast("Không thể tạo URL thanh toán VNPay (HTTP " + response.code() + ")");
                            // Xóa đơn hàng vì không lấy được payment URL
                            deletePendingOrderIfExists(orderId);
                        });
                        return;
                    }
                    String bodyStr = response.body() != null ? response.body().string() : "";
                    String paymentUrl = null;
                    String txnRef = null;
                    try {
                        JSONObject obj = new JSONObject(bodyStr);
                        paymentUrl = obj.optString("paymentUrl", null);
                        txnRef = obj.optString("txnRef", null);
                        if (txnRef != null) {
                            currentTxnRef = txnRef; // Lưu txnRef để xác minh sau
                            android.util.Log.d("CheckoutActivity", "Saved txnRef: " + txnRef);
                        }
                    } catch (Exception parseEx) {
                        android.util.Log.e("CheckoutActivity", "Parse payment URL error", parseEx);
                    }
                    final String finalPaymentUrl = paymentUrl;
                    runOnUiThread(() -> {
                        if (finalPaymentUrl == null || finalPaymentUrl.isEmpty()) {
                            showToast("Không lấy được URL thanh toán VNPay");
                            // Xóa đơn hàng vì không lấy được payment URL
                            deletePendingOrderIfExists(orderId);
                        } else {
                            callback.onSuccess(finalPaymentUrl);
                        }
                    });
                }
            });
        } catch (Exception e) {
            android.util.Log.e("CheckoutActivity", "VNPay payload error", e);
            showToast("Lỗi tạo request VNPay: " + e.getMessage());
            // Xóa đơn hàng vì không lấy được payment URL
            deletePendingOrderIfExists(orderId);
        }
    }
    
    /**
     * Interface callback cho VNPay payment URL
     */
    private interface VNPayPaymentUrlCallback {
        void onSuccess(String paymentUrl);
    }
    
    /**
     * Interface callback cho kiểm tra trạng thái VNPay - thành công
     */
    private interface VNPayStatusSuccessCallback {
        void onStatusReceived(String status); // PENDING, SUCCESS, FAILED
    }
    
    /**
     * Interface callback cho kiểm tra trạng thái VNPay - lỗi
     */
    private interface VNPayStatusErrorCallback {
        void onError(String error);
    }
    
    /**
     * Xử lý kết quả từ VNPayActivity
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == REQUEST_CODE_VNPAY) {
            String orderId = data != null ? data.getStringExtra("order_id") : currentOrderId;
            String orderNumber = data != null ? data.getStringExtra("order_number") : null;
            String txnRefFromIntent = data != null ? data.getStringExtra("txn_ref") : null;

            String txnRefToCheck = txnRefFromIntent != null ? txnRefFromIntent : currentTxnRef;
            
            if (resultCode == RESULT_OK && data != null) {
                // Có response từ VNPay, verify với backend IPN
                boolean isSuccess = data.getBooleanExtra("is_success", false);
                String message = data.getStringExtra("message");
                
                android.util.Log.d("CheckoutActivity", "VNPay payment result: " + 
                                  "orderId=" + orderId + ", txnRef=" + txnRefToCheck + ", success=" + isSuccess);
                
                if (txnRefToCheck != null && !txnRefToCheck.isEmpty()) {
                    // Xác minh với backend IPN trước khi cập nhật Firebase
                    showLoadingDialog("Đang xác nhận thanh toán...");
                    checkVNPayStatusWithRetry(txnRefToCheck, 0, (status) -> {
                        dismissLoadingDialog();
                        if ("SUCCESS".equals(status)) {
                            // Backend IPN đã xác nhận thanh toán thành công
                            if (orderId != null) {
                                updatePaymentAndShowSuccess(orderId, orderNumber, message);
                            } else {
                                showToast("Thanh toán thành công!");
                            }
                        } else if ("FAILED".equals(status)) {
                            // Thanh toán thất bại - xóa đơn hàng
                            showToast("Thanh toán thất bại. Vui lòng thử lại.");
                            deletePendingOrderIfExists(orderId);
                        } else {
                            // Trạng thái PENDING hoặc lỗi - vẫn dùng kết quả từ WebView nhưng cảnh báo
                            android.util.Log.w("CheckoutActivity", "Status check returned: " + status + ", using WebView result");
                            if (isSuccess && orderId != null) {
                                updatePaymentAndShowSuccess(orderId, orderNumber, message);
                            } else {
                                // Nếu WebView result là false, xóa đơn hàng
                                if (!isSuccess && orderId != null) {
                                    deletePendingOrderIfExists(orderId);
                                }
                                showToast("Đang xử lý thanh toán. Vui lòng kiểm tra lại sau.");
                            }
                        }
                    }, (error) -> {
                        dismissLoadingDialog();
                        android.util.Log.e("CheckoutActivity", "Status check error: " + error);
                        // Nếu không kiểm tra được trạng thái, vẫn dùng kết quả từ WebView
                        if (isSuccess && orderId != null) {
                            updatePaymentAndShowSuccess(orderId, orderNumber, message);
                        } else {
                            // Nếu WebView result là false, xóa đơn hàng
                            if (!isSuccess && orderId != null) {
                                deletePendingOrderIfExists(orderId);
                            }
                            showToast("Không thể xác nhận thanh toán. Vui lòng kiểm tra lại sau.");
                        }
                    });
                } else {

                    if (isSuccess && orderId != null) {
                        updatePaymentAndShowSuccess(orderId, orderNumber, message);
                    } else {
                        showToast(message != null ? message : "Thanh toán thất bại");
                        deletePendingOrderIfExists(orderId);
                    }
                }
            } else if (resultCode == RESULT_CANCELED) {
                android.util.Log.d("CheckoutActivity", "VNPay payment cancelled or failed");
                
                // Kiểm tra xem có phải thanh toán thất bại không (có data với is_success = false)
                final boolean isPaymentFailed;
                String toastMessage;
                if (data != null) {
                    boolean isSuccess = data.getBooleanExtra("is_success", true); // Default true để phân biệt với cancel thông thường
                    String message = data.getStringExtra("message");
                    if (!isSuccess) {
                        // Thanh toán thất bại
                        isPaymentFailed = true;
                        toastMessage = message != null ? message : "Thanh toán thất bại";
                    } else {
                        // User cancel thông thường
                        isPaymentFailed = false;
                        toastMessage = "Thanh toán đã bị hủy";
                    }
                } else {
                    isPaymentFailed = false;
                    toastMessage = "Thanh toán đã bị hủy";
                }
                showToast(toastMessage);
                
                currentTxnRef = null; // Khôi phục về null

                String orderIdToDelete = null;
                if (data != null) {
                    orderIdToDelete = data.getStringExtra("order_id");
                }
                if (orderIdToDelete == null || orderIdToDelete.isEmpty()) {
                    orderIdToDelete = pendingOrderId;
                }
                if (orderIdToDelete == null || orderIdToDelete.isEmpty()) {
                    orderIdToDelete = currentOrderId;
                }
                
                final String finalOrderIdToDelete = orderIdToDelete; // Final để dùng trong inner class
                if (finalOrderIdToDelete != null && !finalOrderIdToDelete.isEmpty()) {
                    android.util.Log.d("CheckoutActivity", "Deleting pending order because payment was " + 
                                      (isPaymentFailed ? "failed" : "cancelled") + ": " + finalOrderIdToDelete);
                    firebaseRepository.deleteOrderIfPending(finalOrderIdToDelete, new FirebaseRepository.VoidCallback() {
                        @Override
                        public void onSuccess() {
                            android.util.Log.d("CheckoutActivity", "Pending order deleted successfully after payment " + 
                                              (isPaymentFailed ? "failure" : "cancellation"));
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            android.util.Log.e("CheckoutActivity", "Error deleting pending order after " + 
                                             (isPaymentFailed ? "failure" : "cancellation"), e);
                        }
                    });
                    // Clear pendingOrderId nếu trùng
                    if (pendingOrderId != null && pendingOrderId.equals(finalOrderIdToDelete)) {
                        pendingOrderId = null;
                    }
                }
            }
        }
    }
    
    /**
     * Cập nhật trạng thái thanh toán và hiển thị thông báo thành công
     */
    private void updatePaymentAndShowSuccess(String orderId, String orderNumber, String message) {
        // Clear pendingOrderId vì thanh toán đã thành công
        if (pendingOrderId != null && pendingOrderId.equals(orderId)) {
            pendingOrderId = null;
        }
        
        firebaseRepository.updatePaymentStatus(orderId, "PAID", 
                        new FirebaseRepository.VoidCallback() {
                            @Override
                            public void onSuccess() {
                                firebaseRepository.getOrderById(orderId, 
                                    new FirebaseRepository.OrderCallback() {
                                        @Override
                                        public void onSuccess(Order order) {
                                            handlePaymentSuccess(orderId, orderNumber, order);
                                        }
                                        
                                        @Override
                                        public void onError(Exception e) {
                                            showSuccessDialog(orderId, orderNumber, message != null ? message : "Thanh toán thành công!");
                                        }
                                    });
                            }
                            
                            @Override
                            public void onError(Exception e) {
                    android.util.Log.e("CheckoutActivity", "Error updating payment status", e);
                                showToast("Lỗi khi cập nhật đơn hàng: " + e.getMessage());
                            }
                        });
    }
    
    /**
     * Kiểm tra trạng thái thanh toán VNPay từ backend
     */
    private void checkVNPayStatusWithRetry(String txnRef, int retryCount, 
                                          VNPayStatusSuccessCallback callback, 
                                          VNPayStatusErrorCallback errorCallback) {
        if (retryCount >= 5) {
            errorCallback.onError("Đã thử quá nhiều lần");
            return;
        }
        
        String apiUrl = VNPAY_BACKEND_BASE_URL + "/api/payments/vnpay/status?txnRef=" + txnRef;
        
        Request request = new Request.Builder()
                .url(apiUrl)
                .get()
                .build();
        
        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                android.util.Log.e("CheckoutActivity", "Status check failed, retry: " + retryCount, e);
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    checkVNPayStatusWithRetry(txnRef, retryCount + 1, callback, errorCallback);
                }, 2000);
            }
            
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    android.util.Log.e("CheckoutActivity", "Status check HTTP error: " + response.code());
                    if (retryCount < 3) {
                        new Handler(Looper.getMainLooper()).postDelayed(() -> {
                            checkVNPayStatusWithRetry(txnRef, retryCount + 1, callback, errorCallback);
                        }, 2000);
                } else {
                        runOnUiThread(() -> errorCallback.onError("HTTP " + response.code()));
                    }
                    return;
                }
                
                String bodyStr = response.body() != null ? response.body().string() : "";
                String status = null;
                try {
                    JSONObject obj = new JSONObject(bodyStr);
                    status = obj.optString("status", null);
                } catch (Exception parseEx) {
                    android.util.Log.e("CheckoutActivity", "Parse status error", parseEx);
                }
                
                final String finalStatus = status;
                runOnUiThread(() -> {
                    if (finalStatus == null || finalStatus.isEmpty()) {
                        errorCallback.onError("Không lấy được trạng thái");
                    } else if ("PENDING".equals(finalStatus) && retryCount < 4) {
                        // Nếu vẫn PENDING và chưa hết retry, poll lại sau 3 giây
                        android.util.Log.d("CheckoutActivity", "Status PENDING, polling again...");
                        new Handler(Looper.getMainLooper()).postDelayed(() -> {
                            checkVNPayStatusWithRetry(txnRef, retryCount + 1, callback, errorCallback);
                        }, 3000);
                    } else {
                        callback.onStatusReceived(finalStatus);
                    }
                });
            }
        });
    }
    
    /**
     * Hiển thị loading dialog
     */
    private AlertDialog loadingDialog = null;
    
    private void showLoadingDialog(String message) {
        if (loadingDialog == null || !loadingDialog.isShowing()) {
            loadingDialog = new AlertDialog.Builder(this)
                    .setMessage(message)
                    .setCancelable(false)
                    .create();
            loadingDialog.show();
            }
    }
    
    private void dismissLoadingDialog() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
    }
    
    /**
     * Hiển thị dialog thành công với custom layout
     */
    private void showSuccessDialog(String orderId, String orderNumber, String message) {
        // Inflate custom layout
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_order_success, null);
        
        // Get views
        TextView tvMessage = dialogView.findViewById(R.id.tv_message);
        TextView tvOrderNumber = dialogView.findViewById(R.id.tv_order_number);
        TextView tvInfo = dialogView.findViewById(R.id.tv_info);
        Button btnViewOrder = dialogView.findViewById(R.id.btn_view_order);
        Button btnHome = dialogView.findViewById(R.id.btn_home);
        
        // Set content
        tvMessage.setText(message);
        tvOrderNumber.setText(orderNumber);
        tvInfo.setText("Chúng tôi sẽ xử lý đơn hàng của bạn sớm nhất.");
        
        // Create dialog
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create();
        
        // Setup button click listeners
        btnViewOrder.setOnClickListener(v -> {
            dialog.dismiss();
            // Navigate to OrderDetailActivity
            if (orderId != null && !orderId.isEmpty()) {
                Intent intent = new Intent(this, OrderDetailActivity.class);
                intent.putExtra("order_id_string", orderId);
                startActivity(intent);
            } else {
                // Fallback: navigate to order history
                Intent intent = new Intent(this, OrderHistoryActivity.class);
                startActivity(intent);
            }
            finish();
        });
        
        btnHome.setOnClickListener(v -> {
            dialog.dismiss();
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
        
        dialog.show();
    }

    /**
     * Gửi email xác nhận đơn hàng
     */
    private void sendOrderConfirmationEmail(Order order, List<OrderItem> orderItems, String orderId) {
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
            android.util.Log.w("CheckoutActivity", "Cannot send email: No user Firebase doc ID");
            return;
        }

        // Load user info
        firebaseRepository.getUserById(userFirebaseDocId, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount user) {
                if (user == null || user.email == null || user.email.isEmpty()) {
                    android.util.Log.w("CheckoutActivity", "Cannot send email: No user email");
                    return;
                }

                // Load product info cho các order items
                loadProductInfosForEmail(orderItems, (productInfos) -> {
                    EmailService emailService = new EmailService();
                    emailService.sendOrderConfirmationEmail(
                        order,
                        user.email,
                        user.fullName != null ? user.fullName : user.username,
                        user.phone != null ? user.phone : "",
                        selectedAddress,
                        orderItems,
                        productInfos,
                        new Callback() {
                            @Override
                            public void onFailure(Call call, IOException e) {
                                android.util.Log.e("CheckoutActivity", "Lỗi gửi email xác nhận đơn hàng: " + e.getMessage());
                            }
                            @Override
                            public void onResponse(Call call, Response response) {
                                android.util.Log.d("CheckoutActivity", "Email xác nhận đơn hàng đã được gửi");
                            }
                        }
                    );
                });
            }

            @Override
            public void onError(Exception e) {
                android.util.Log.e("CheckoutActivity", "Lỗi load user info để gửi email: " + e.getMessage());
            }
        });
    }

    /**
     * Load thông tin sản phẩm cho email
     */
    private void loadProductInfosForEmail(List<OrderItem> orderItems, 
                                          java.util.function.Consumer<List<EmailService.ProductInfo>> callback) {
        List<EmailService.ProductInfo> productInfos = new ArrayList<>();
        final int[] loadedCount = {0};
        final int totalCount = orderItems.size();

        if (totalCount == 0) {
            callback.accept(productInfos);
            return;
        }

        for (OrderItem item : orderItems) {
            String productId = item.productFirebaseDocumentId != null && !item.productFirebaseDocumentId.isEmpty()
                ? item.productFirebaseDocumentId
                : String.valueOf(item.productId);

            firebaseRepository.getProductById(productId, new FirebaseRepository.ProductCallback() {
                @Override
                public void onSuccess(Product product) {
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
     * Gửi email thanh toán thành công
     */
    private void sendPaymentSuccessEmail(Order order, String orderNumber, List<OrderItem> orderItems) {
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
            android.util.Log.w("CheckoutActivity", "Cannot send payment success email: No user Firebase doc ID");
            return;
        }

        // Load user info
        firebaseRepository.getUserById(userFirebaseDocId, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount user) {
                if (user == null || user.email == null || user.email.isEmpty()) {
                    android.util.Log.w("CheckoutActivity", "Cannot send payment success email: No user email");
                    return;
                }

                // Lấy transaction ID từ VNPay (nếu có)
                String transactionId = currentTxnRef != null ? currentTxnRef : "N/A";

                // Load product info nếu có orderItems
                if (orderItems != null && !orderItems.isEmpty()) {
                    loadProductInfosForEmail(orderItems, (productInfos) -> {
                        EmailService emailService = new EmailService();
                        emailService.sendPaymentSuccessEmail(
                            user.email,
                            orderNumber,
                            transactionId,
                            order.paymentMethod != null ? order.paymentMethod : "VNPAY",
                            order.totalAmount,
                            user.fullName != null ? user.fullName : user.username,
                            user.phone != null ? user.phone : "",
                            selectedAddress,
                            orderItems,
                            productInfos,
                            new Callback() {
                                @Override
                                public void onFailure(Call call, IOException e) {
                                    android.util.Log.e("CheckoutActivity", "Lỗi gửi email thanh toán thành công: " + e.getMessage());
                                }
                                @Override
                                public void onResponse(Call call, Response response) {
                                    android.util.Log.d("CheckoutActivity", "Email thanh toán thành công đã được gửi");
                                }
                            }
                        );
                    });
                } else {
                    // Gửi email không có chi tiết đơn hàng
                    EmailService emailService = new EmailService();
                    emailService.sendPaymentSuccessEmail(
                        user.email,
                        orderNumber,
                        transactionId,
                        order.paymentMethod != null ? order.paymentMethod : "VNPAY",
                        order.totalAmount,
                        user.fullName != null ? user.fullName : user.username,
                        user.phone != null ? user.phone : "",
                        selectedAddress,
                        null,
                        null,
                        new Callback() {
                            @Override
                            public void onFailure(Call call, IOException e) {
                                android.util.Log.e("CheckoutActivity", "Lỗi gửi email thanh toán thành công: " + e.getMessage());
                            }
                            @Override
                            public void onResponse(Call call, Response response) {
                                android.util.Log.d("CheckoutActivity", "Email thanh toán thành công đã được gửi");
                            }
                        }
                    );
                }
            }

            @Override
            public void onError(Exception e) {
                android.util.Log.e("CheckoutActivity", "Lỗi load user info để gửi email thanh toán: " + e.getMessage());
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopPaymentMonitoring();
        
        // Xóa đơn hàng đang pending nếu user quay lại trước khi hoàn tất
        if (pendingOrderId != null && !pendingOrderId.isEmpty()) {
            android.util.Log.d("CheckoutActivity", "Deleting pending order because activity is being destroyed: " + pendingOrderId);
            firebaseRepository.deleteOrderIfPending(pendingOrderId, new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("CheckoutActivity", "Pending order deleted successfully: " + pendingOrderId);
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("CheckoutActivity", "Error deleting pending order: " + pendingOrderId, e);
                }
            });
            pendingOrderId = null;
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
    
    /**
     * Xóa đơn hàng pending nếu tồn tại
     * Dùng khi thanh toán thất bại
     */
    private void deletePendingOrderIfExists(String orderId) {
        if (orderId != null && !orderId.isEmpty()) {
            android.util.Log.d("CheckoutActivity", "Deleting pending order because payment failed: " + orderId);
            firebaseRepository.deleteOrderIfPending(orderId, new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("CheckoutActivity", "Pending order deleted successfully after payment failure");
                    // Clear pendingOrderId nếu trùng
                    if (pendingOrderId != null && pendingOrderId.equals(orderId)) {
                        pendingOrderId = null;
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("CheckoutActivity", "Error deleting pending order after payment failure", e);
                }
            });
        }
    }
}