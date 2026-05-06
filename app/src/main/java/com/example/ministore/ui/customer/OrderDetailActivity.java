package com.example.ministore.ui.customer;

import android.content.Intent;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ministore.R;
import com.example.ministore.data.model.Order;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.data.model.Address;
import com.example.ministore.data.model.Review;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.ui.auth.LoginActivity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.LinearLayout;
import androidx.appcompat.app.AlertDialog;
import androidx.annotation.NonNull;
import java.util.ArrayList;
import java.util.List;

/**
 * Activity hiển thị chi tiết đơn hàng
 * Hiển thị: thông tin đơn hàng, địa chỉ giao hàng, danh sách sản phẩm, trạng thái thanh toán
 * Chức năng: hủy đơn hàng (nếu PENDING), đánh giá sản phẩm (nếu DELIVERED)
 * Xác minh đơn hàng thuộc về người dùng hiện tại trước khi hiển thị
 */
public class OrderDetailActivity extends BaseActivity {

    private TextView tvOrderId;
    private TextView tvOrderDate;
    private TextView tvOrderStatus;
    private TextView tvOrderTotal;
    private TextView tvShippingAddress;
    private TextView tvPaymentMethod;
    private TextView tvPaymentStatus;
    private RecyclerView rvReviewProducts;
    private FirebaseRepository firebaseRepository;
    private Order order;
    private List<OrderItem> orderItems;
    
    // UI elements for actions
    private android.view.ViewGroup cardReview;
    private LinearLayout layoutActionButtons;
    private Button btnCancelOrder;

    @Override
    protected void setupUI() {
        // Kiểm tra người dùng đã đăng nhập chưa
        if (!isLoggedIn()) {
            showToast("Vui lòng đăng nhập để xem chi tiết đơn hàng");
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.customer_activity_order_detail);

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
        rvReviewProducts = findViewById(R.id.rv_review_products);
        cardReview = findViewById(R.id.card_review);
        layoutActionButtons = findViewById(R.id.layout_action_buttons);
        btnCancelOrder = findViewById(R.id.btn_cancel_order);

        firebaseRepository = FirebaseRepository.getInstance();
        
        // Thiết lập nút hủy đơn hàng
        if (btnCancelOrder != null) {
            btnCancelOrder.setOnClickListener(v -> showCancelOrderDialog());
        }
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
        android.util.Log.d("OrderDetailActivity", "Loading shipping address with ID: " + addressId);
        firebaseRepository.getAddressById(String.valueOf(addressId), new FirebaseRepository.AddressCallback() {
            @Override
            public void onSuccess(Address address) {
                if (address != null) {
                    android.util.Log.d("OrderDetailActivity", "Address loaded successfully");
                    // Định dạng chuỗi địa chỉ
                    StringBuilder addressText = new StringBuilder();
                    if (address.fullName != null && !address.fullName.isEmpty()) {
                        addressText.append(address.fullName);
                    }
                    if (address.phone != null && !address.phone.isEmpty()) {
                        if (addressText.length() > 0) addressText.append(" - ");
                        addressText.append(address.phone);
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
                    
                    if (addressText.length() > 0) {
                        tvShippingAddress.setText(addressText.toString());
                    } else {
                        tvShippingAddress.setText("Chưa có địa chỉ giao hàng");
                    }
                } else {
                    android.util.Log.w("OrderDetailActivity", "Address not found for ID: " + addressId);
                    tvShippingAddress.setText("Chưa có địa chỉ giao hàng");
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("OrderDetailActivity", "Error loading address", e);
                tvShippingAddress.setText("Chưa có địa chỉ giao hàng");
            }
        });
    }

    private void loadOrderData() {
        Intent intent = getIntent();
        int orderId = intent.getIntExtra("order_id", -1);
        String orderIdString = intent.getStringExtra("order_id_string");
        
        if (orderId == -1 && orderIdString == null) {
            finish();
            return;
        }

        // Lấy chi tiết đơn hàng từ Firebase
        String idToUse = orderIdString != null ? orderIdString : String.valueOf(orderId);
        
        // Hiển thị loading
        tvOrderId.setText("Đang tải...");
        tvOrderDate.setText("Đang tải...");
        tvOrderStatus.setText("Đang tải...");
        tvOrderTotal.setText("Đang tải...");
        tvShippingAddress.setText("Đang tải...");
        tvPaymentMethod.setText("Đang tải...");
        if (tvPaymentStatus != null) tvPaymentStatus.setText("Đang tải...");
        
        /**
         * Tải đơn hàng từ Firebase và hiển thị thông tin
         * Xác minh đơn hàng thuộc về người dùng hiện tại trước khi hiển thị
         */
        firebaseRepository.getOrderById(idToUse, new FirebaseRepository.OrderCallback() {
            @Override
            public void onSuccess(Order loadedOrder) {
                order = loadedOrder;
                
                // Xác minh đơn hàng thuộc về người dùng hiện tại
                String currentUserFirebaseDocId = getCurrentUserFirebaseDocId();
                int currentUserId = getCurrentUserId();
                boolean isOrderOwner = false;
                
                android.util.Log.d("OrderDetailActivity", "Checking order ownership:");
                android.util.Log.d("OrderDetailActivity", "  order.userFirebaseDocumentId: " + order.userFirebaseDocumentId);
                android.util.Log.d("OrderDetailActivity", "  order.userId: " + order.userId);
                android.util.Log.d("OrderDetailActivity", "  currentUserFirebaseDocId: " + currentUserFirebaseDocId);
                android.util.Log.d("OrderDetailActivity", "  currentUserId: " + currentUserId);
                
                // Ưu tiên 1: So sánh theo Firebase document ID nếu cả hai đều có
                if (order.userFirebaseDocumentId != null && !order.userFirebaseDocumentId.isEmpty() &&
                    currentUserFirebaseDocId != null && !currentUserFirebaseDocId.isEmpty()) {
                    isOrderOwner = order.userFirebaseDocumentId.equals(currentUserFirebaseDocId);
                    android.util.Log.d("OrderDetailActivity", "  Compared by Firebase doc ID: " + isOrderOwner);
                }
                // Ưu tiên 2: Dự phòng so sánh theo userId
                else if (order.userId > 0 && currentUserId > 0) {
                    isOrderOwner = (order.userId == currentUserId);
                    android.util.Log.d("OrderDetailActivity", "  Compared by userId: " + isOrderOwner);
                }
                // Ưu tiên 3: Nếu đơn hàng có userFirebaseDocumentId nhưng người dùng hiện tại không có, thử phân tích
                else if (order.userFirebaseDocumentId != null && !order.userFirebaseDocumentId.isEmpty() &&
                         currentUserId > 0) {
                    // Thử phân tích order.userFirebaseDocumentId để xem có khớp với currentUserId không
                    try {
                        String cleanId = order.userFirebaseDocumentId.replaceFirst("^0+", "");
                        if (cleanId.isEmpty()) cleanId = "0";
                        int orderUserIdFromDocId = Integer.parseInt(cleanId);
                        isOrderOwner = (orderUserIdFromDocId == currentUserId);
                        android.util.Log.d("OrderDetailActivity", "  Compared by parsing Firebase doc ID to userId: " + isOrderOwner);
                    } catch (NumberFormatException e) {
                        // Không thể phân tích, bỏ qua
                        android.util.Log.w("OrderDetailActivity", "  Cannot parse order.userFirebaseDocumentId: " + order.userFirebaseDocumentId);
                    }
                }
                
                android.util.Log.d("OrderDetailActivity", "  Final isOrderOwner: " + isOrderOwner);
                
                if (!isOrderOwner) {
                    android.util.Log.w("OrderDetailActivity", "Access denied - order does not belong to current user");
                    showToast("Bạn không có quyền xem đơn hàng này");
            finish();
            return;
        }

        // Hiển thị thông tin đơn hàng - sử dụng orderNumber (giống như view admin)
                String orderDisplayId = (order.orderNumber != null && !order.orderNumber.isEmpty())
                    ? order.orderNumber
                    : ((order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty())
                        ? order.firebaseDocumentId
                        : String.valueOf(order.id));
                tvOrderId.setText("Đơn hàng #" + orderDisplayId);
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
                
                // Tải chi tiết địa chỉ giao hàng
                if (order.shippingAddressId > 0) {
                    loadShippingAddress(order.shippingAddressId);
                } else {
                    tvShippingAddress.setText("Chưa có địa chỉ giao hàng");
                }
                
                // Tải các sản phẩm đơn hàng sử dụng Firebase document ID (cho phần đánh giá)
                String orderIdForItems = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()) 
                    ? order.firebaseDocumentId 
                    : idToUse;
                loadOrderItems(orderIdForItems);
                
                // Thiết lập UI dựa trên trạng thái đơn hàng
                setupUIByOrderStatus();
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("OrderDetailActivity", "Error loading order: " + e.getMessage());
                showToast("Lỗi khi tải thông tin đơn hàng");
                finish();
            }
        });
    }
    
    private void loadOrderItems(String orderId) {
        firebaseRepository.getOrderItemsByOrderId(orderId, new FirebaseRepository.OrderItemsCallback() {
            @Override
            public void onSuccess(List<OrderItem> items) {
                orderItems = items;
                android.util.Log.d("OrderDetailActivity", "Loaded " + (items != null ? items.size() : 0) + " order items");
                // Cập nhật phần đánh giá nếu nó đang hiển thị (cho đơn hàng DELIVERED)
                if (cardReview != null && cardReview.getVisibility() == View.VISIBLE) {
                    setupReviewSection();
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("OrderDetailActivity", "Error loading order items: " + e.getMessage());
                orderItems = new ArrayList<>();
            }
        });
    }
    
    /**
     * Setup UI based on order status
     */
    private void setupUIByOrderStatus() {
        if (order == null) return;

        // Chuẩn hóa trạng thái thành chữ hoa để nhất quán
        String status = order.status != null ? order.status.toUpperCase() : "";
        android.util.Log.d("OrderDetailActivity", "Setting up UI for order status: " + status);
        
        // Hiển thị phần đánh giá cho đơn hàng DELIVERED
        if ("DELIVERED".equals(status)) {
            android.util.Log.d("OrderDetailActivity", "Order is DELIVERED, showing review section");
            if (cardReview != null) {
                cardReview.setVisibility(View.VISIBLE);
            }
            if (layoutActionButtons != null) {
                layoutActionButtons.setVisibility(View.GONE);
            }
            // setupReviewSection() sẽ được gọi sau khi orderItems được tải
            if (orderItems != null && !orderItems.isEmpty()) {
                android.util.Log.d("OrderDetailActivity", "OrderItems already loaded, setting up review section");
                setupReviewSection();
            } else {
                android.util.Log.d("OrderDetailActivity", "OrderItems not loaded yet, will setup after loading");
            }
        }
        // Hiển thị nút hủy chỉ cho đơn hàng PENDING
        else if ("PENDING".equals(status)) {
            if (cardReview != null) {
                cardReview.setVisibility(View.GONE);
            }
            if (layoutActionButtons != null) {
                layoutActionButtons.setVisibility(View.VISIBLE);
            }
            if (btnCancelOrder != null) {
                btnCancelOrder.setVisibility(View.VISIBLE);
            }
        }
        // Ẩn cả hai cho các trạng thái khác (PROCESSING, SHIPPED, v.v.)
        else {
            if (cardReview != null) {
                cardReview.setVisibility(View.GONE);
            }
            if (layoutActionButtons != null) {
                layoutActionButtons.setVisibility(View.GONE);
            }
        }
    }
    
    /**
     * Setup review section - show products that can be reviewed
     */
    private void setupReviewSection() {
        if (orderItems == null || orderItems.isEmpty()) {
            android.util.Log.w("OrderDetailActivity", "Cannot setup review section: orderItems is null or empty");
            return;
        }
        
        android.util.Log.d("OrderDetailActivity", "Setting up review section with " + orderItems.size() + " items");
        
        // Tạo adapter cho sản phẩm đánh giá
        ReviewProductAdapter reviewAdapter = new ReviewProductAdapter(
            orderItems, 
            order,
            (orderItem, rating, comment, onSuccess, onError) -> submitReview(orderItem, rating, comment, onSuccess, onError),
            (orderItem, existingReview, rating, comment, onSuccess, onError) -> updateReview(orderItem, existingReview, rating, comment, onSuccess, onError),
            (orderItem, existingReview, onSuccess, onError) -> deleteReview(orderItem, existingReview, onSuccess, onError)
        );
        rvReviewProducts.setLayoutManager(new LinearLayoutManager(this));
        rvReviewProducts.setAdapter(reviewAdapter);
    }
    
    /**
     * Helper method để lấy Firebase document IDs từ OrderItem và Order
     */
    private String[] getFirebaseDocumentIds(OrderItem orderItem) {
        String productFirebaseDocId = (orderItem.productFirebaseDocumentId != null && !orderItem.productFirebaseDocumentId.isEmpty())
            ? orderItem.productFirebaseDocumentId
            : null;
        
        String orderFirebaseDocId = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty())
            ? order.firebaseDocumentId
            : null;
        
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        
        return new String[]{userFirebaseDocId, productFirebaseDocId, orderFirebaseDocId};
    }
    
    /**
     * Gửi đánh giá sản phẩm lên Firebase
     * Kiểm tra duplicate review trước khi tạo mới (ràng buộc user + product + order)
     * @param orderItem Mục đơn hàng cần đánh giá
     * @param rating Điểm đánh giá (1-5)
     * @param comment Nội dung đánh giá
     * @param onSuccess Callback khi thành công
     * @param onError Callback khi thất bại
     */
    private void submitReview(OrderItem orderItem, int rating, String comment, Runnable onSuccess, Runnable onError) {
        String[] firebaseDocIds = getFirebaseDocumentIds(orderItem);
        String userFirebaseDocId = firebaseDocIds[0];
        String productFirebaseDocId = firebaseDocIds[1];
        String orderFirebaseDocId = firebaseDocIds[2];
        
        // Xác thực Firebase document IDs
        if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
            showToast("Lỗi: Không xác định được người dùng");
            if (onError != null) onError.run();
            return;
        }
        
        if (productFirebaseDocId == null || productFirebaseDocId.isEmpty()) {
            showToast("Lỗi: Không xác định được sản phẩm");
            if (onError != null) onError.run();
            return;
        }
        
        if (orderFirebaseDocId == null || orderFirebaseDocId.isEmpty()) {
            showToast("Lỗi: Không xác định được đơn hàng");
            if (onError != null) onError.run();
            return;
        }
        
        // Kiểm tra duplicate review (ràng buộc user_firebase_document_id + product_firebase_doc_id + order_firebase_document_id)
        firebaseRepository.getReviewByUserAndProductAndOrder(userFirebaseDocId, productFirebaseDocId, orderFirebaseDocId, new FirebaseRepository.ReviewCallback() {
            @Override
            public void onSuccess(Review existingReview) {
                if (existingReview != null) {
                    // Đã có review, không cho tạo mới
                    showToast("Bạn đã đánh giá sản phẩm này rồi. Vui lòng sửa đánh giá hiện có.");
                    if (onError != null) onError.run();
                    return;
                }
                
                // Chưa có review, tạo mới
                Review review = new Review(userFirebaseDocId, productFirebaseDocId, orderFirebaseDocId, rating, comment);
                
                android.util.Log.d("OrderDetailActivity", "Submitting review:");
                android.util.Log.d("OrderDetailActivity", "  userFirebaseDocId: " + userFirebaseDocId);
                android.util.Log.d("OrderDetailActivity", "  productFirebaseDocId: " + productFirebaseDocId);
                android.util.Log.d("OrderDetailActivity", "  orderFirebaseDocId: " + orderFirebaseDocId);
                android.util.Log.d("OrderDetailActivity", "  rating: " + rating);
                
                firebaseRepository.createReview(review, new FirebaseRepository.VoidCallback() {
                    @Override
                    public void onSuccess() {
                        showToast("Đánh giá đã được gửi thành công!");
                        if (onSuccess != null) onSuccess.run();
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        android.util.Log.e("OrderDetailActivity", "Error submitting review", e);
                        showToast("Lỗi khi gửi đánh giá: " + e.getMessage());
                        if (onError != null) onError.run();
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("OrderDetailActivity", "Error checking duplicate review", e);
                showToast("Lỗi khi kiểm tra đánh giá: " + e.getMessage());
                if (onError != null) onError.run();
            }
        });
    }
    
    /**
     * Update review đã tồn tại
     */
    private void updateReview(OrderItem orderItem, Review existingReview, int rating, String comment, Runnable onSuccess, Runnable onError) {
        if (existingReview == null || existingReview.firebaseDocumentId == null || existingReview.firebaseDocumentId.isEmpty()) {
            showToast("Lỗi: Không tìm thấy đánh giá để cập nhật");
            if (onError != null) onError.run();
            return;
        }
        
        // Cập nhật dữ liệu đánh giá
        existingReview.rating = rating;
        existingReview.comment = comment;
        
        firebaseRepository.updateReview(existingReview.firebaseDocumentId, existingReview, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                showToast("Đánh giá đã được cập nhật thành công!");
                if (onSuccess != null) onSuccess.run();
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("OrderDetailActivity", "Error updating review", e);
                showToast("Lỗi khi cập nhật đánh giá: " + e.getMessage());
                if (onError != null) onError.run();
            }
        });
    }
    
    /**
     * Delete review
     */
    private void deleteReview(OrderItem orderItem, Review existingReview, Runnable onSuccess, Runnable onError) {
        if (existingReview == null || existingReview.firebaseDocumentId == null || existingReview.firebaseDocumentId.isEmpty()) {
            showToast("Lỗi: Không tìm thấy đánh giá để xóa");
            if (onError != null) onError.run();
            return;
        }
        
        // Hiển thị dialog xác nhận
        new AlertDialog.Builder(this)
            .setTitle("Xóa đánh giá")
            .setMessage("Bạn có chắc chắn muốn xóa đánh giá này?")
            .setPositiveButton("Xóa", (dialog, which) -> {
                firebaseRepository.deleteReview(existingReview.firebaseDocumentId, new FirebaseRepository.VoidCallback() {
                    @Override
                    public void onSuccess() {
                        showToast("Đánh giá đã được xóa thành công!");
                        if (onSuccess != null) onSuccess.run();
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        android.util.Log.e("OrderDetailActivity", "Error deleting review", e);
                        showToast("Lỗi khi xóa đánh giá: " + e.getMessage());
                        if (onError != null) onError.run();
                    }
                });
            })
            .setNegativeButton("Hủy", null)
            .show();
    }
    
    /**
     * Show cancel order confirmation dialog
     */
    private void showCancelOrderDialog() {
        new AlertDialog.Builder(this)
            .setTitle("Hủy đơn hàng")
            .setMessage("Bạn có chắc chắn muốn hủy đơn hàng này?")
            .setPositiveButton("Hủy đơn", (dialog, which) -> cancelOrder())
            .setNegativeButton("Không", null)
            .show();
    }
    
    /**
     * Hủy đơn hàng - cập nhật trạng thái thành CANCELLED
     * Chỉ cho phép hủy đơn hàng có trạng thái PENDING
     * Tạo thông báo và cập nhật UI sau khi hủy thành công
     */
    private void cancelOrder() {
        if (order == null || order.firebaseDocumentId == null || order.firebaseDocumentId.isEmpty()) {
            showToast("Lỗi: Không thể hủy đơn hàng");
            return;
        }
        
        // Vô hiệu hóa nút trong khi cập nhật
        if (btnCancelOrder != null) {
            btnCancelOrder.setEnabled(false);
            btnCancelOrder.setText("Đang hủy...");
        }
        
        firebaseRepository.updateOrderStatus(order.firebaseDocumentId, "CANCELLED", new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                // Tạo thông báo cho việc hủy đơn hàng
                String userFirebaseDocId = getCurrentUserFirebaseDocId();
                if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty() 
                    && order.orderNumber != null && !order.orderNumber.isEmpty()) {
                    com.example.ministore.utils.NotificationManager notificationManager = 
                        com.example.ministore.utils.NotificationManager.getInstance(OrderDetailActivity.this);
                    notificationManager.createOrderStatusNotification(userFirebaseDocId, order.orderNumber, "CANCELLED");
                }
                
                showToast("Đơn hàng đã được hủy thành công");
                // Cập nhật trạng thái đơn hàng local
                order.status = "CANCELLED";
                tvOrderStatus.setText(getStatusText(order.status));
                // Ẩn nút hủy
                if (layoutActionButtons != null) {
                    layoutActionButtons.setVisibility(View.GONE);
                }
                // Thông báo OrderHistoryActivity để làm mới (qua result)
                setResult(RESULT_OK);
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("OrderDetailActivity", "Error cancelling order", e);
                showToast("Lỗi khi hủy đơn hàng: " + e.getMessage());
                if (btnCancelOrder != null) {
                    btnCancelOrder.setEnabled(true);
                    btnCancelOrder.setText("Hủy đơn hàng");
                }
            }
        });
    }
    
    /**
     * Interface for review product submit listener
     */
    interface OnReviewSubmitListener {
        void onSubmitReview(OrderItem orderItem, int rating, String comment, Runnable onSuccess, Runnable onError);
    }
    
    /**
     * Interface for review edit listener
     */
    interface OnReviewEditListener {
        void onEditReview(OrderItem orderItem, Review existingReview, int rating, String comment, Runnable onSuccess, Runnable onError);
    }
    
    /**
     * Interface for review delete listener
     */
    interface OnReviewDeleteListener {
        void onDeleteReview(OrderItem orderItem, Review existingReview, Runnable onSuccess, Runnable onError);
    }
    
    /**
     * Simple adapter for review products
     */
    private class ReviewProductAdapter extends RecyclerView.Adapter<ReviewProductAdapter.ReviewProductViewHolder> {
        private List<OrderItem> items;
        private Order order;
        private OnReviewSubmitListener submitListener;
        private OnReviewEditListener editListener;
        private OnReviewDeleteListener deleteListener;
        private FirebaseRepository firebaseRepository;
        private String currentUserFirebaseDocId;
        
        ReviewProductAdapter(List<OrderItem> items, Order order, 
                            OnReviewSubmitListener submitListener,
                            OnReviewEditListener editListener,
                            OnReviewDeleteListener deleteListener) {
            this.items = items;
            this.order = order;
            this.submitListener = submitListener;
            this.editListener = editListener;
            this.deleteListener = deleteListener;
            this.firebaseRepository = FirebaseRepository.getInstance();
            this.currentUserFirebaseDocId = getCurrentUserFirebaseDocId();
        }
        
        @NonNull
        @Override
        public ReviewProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = android.view.LayoutInflater.from(parent.getContext())
                .inflate(R.layout.customer_item_review_product, parent, false);
            return new ReviewProductViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull ReviewProductViewHolder holder, int position) {
            OrderItem item = items.get(position);
            holder.bind(item);
        }
        
        @Override
        public int getItemCount() {
            return items != null ? items.size() : 0;
        }
        
        class ReviewProductViewHolder extends RecyclerView.ViewHolder {
            TextView tvProductName;
            TextView tvQuantity;
            RatingBar ratingBar;
            EditText etComment;
            Button btnSubmitReview;
            LinearLayout layoutReviewForm;
            LinearLayout layoutReviewSubmitted;
            RatingBar ratingBarSubmitted;
            TextView tvCommentSubmitted;
            Button btnEditReview;
            Button btnDeleteReview;
            Review currentReview; // Lưu review hiện tại nếu đã submit
            
            ReviewProductViewHolder(@NonNull View itemView) {
                super(itemView);
                tvProductName = itemView.findViewById(R.id.tv_product_name);
                tvQuantity = itemView.findViewById(R.id.tv_quantity);
                ratingBar = itemView.findViewById(R.id.rating_bar);
                etComment = itemView.findViewById(R.id.et_comment);
                btnSubmitReview = itemView.findViewById(R.id.btn_submit_review);
                layoutReviewForm = itemView.findViewById(R.id.layout_review_form);
                layoutReviewSubmitted = itemView.findViewById(R.id.layout_review_submitted);
                ratingBarSubmitted = itemView.findViewById(R.id.rating_bar_submitted);
                tvCommentSubmitted = itemView.findViewById(R.id.tv_comment_submitted);
                btnEditReview = itemView.findViewById(R.id.btn_edit_review);
                btnDeleteReview = itemView.findViewById(R.id.btn_delete_review);
            }
            
            void bind(OrderItem item) {
                // Hiển thị số lượng
                tvQuantity.setText("x" + item.quantity);
                
                // Đặt lại trạng thái
                currentReview = null;
                layoutReviewForm.setVisibility(View.GONE);
                layoutReviewSubmitted.setVisibility(View.GONE);
                
                // Tải tên sản phẩm từ Firebase
                String productIdStr = (item.productFirebaseDocumentId != null && !item.productFirebaseDocumentId.isEmpty())
                    ? item.productFirebaseDocumentId
                    : String.valueOf(item.productId);
                
                firebaseRepository.getProductById(productIdStr, new FirebaseRepository.ProductCallback() {
                    @Override
                    public void onSuccess(com.example.ministore.data.model.Product product) {
                        if (product != null) {
                            tvProductName.setText(product.name);
                        } else {
                            tvProductName.setText("Sản phẩm #" + item.productId);
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        tvProductName.setText("Sản phẩm #" + item.productId);
                    }
                });
                
                // Lấy Firebase document IDs để kiểm tra đánh giá hiện có
                String[] firebaseDocIds = getFirebaseDocumentIds(item);
                String userFirebaseDocId = firebaseDocIds[0];
                String productFirebaseDocId = firebaseDocIds[1];
                String orderFirebaseDocId = firebaseDocIds[2];
                
                // Kiểm tra xem đánh giá đã tồn tại chưa (ràng buộc user_firebase_document_id + product_firebase_doc_id + order_firebase_document_id)
                if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty() &&
                    productFirebaseDocId != null && !productFirebaseDocId.isEmpty() &&
                    orderFirebaseDocId != null && !orderFirebaseDocId.isEmpty()) {
                    firebaseRepository.getReviewByUserAndProductAndOrder(userFirebaseDocId, productFirebaseDocId, orderFirebaseDocId, 
                        new FirebaseRepository.ReviewCallback() {
                            @Override
                            public void onSuccess(Review review) {
                                if (review != null) {
                                    // Đã có review, hiển thị review đã submit
                                    currentReview = review;
                                    displaySubmittedReview(review);
                                } else {
                                    // Chưa có đánh giá, hiển thị form
                                    displayReviewForm();
                                }
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                android.util.Log.e("ReviewProductAdapter", "Error loading review", e);
                                // Khi lỗi, hiển thị form
                                displayReviewForm();
                            }
                        });
                } else {
                    // IDs không hợp lệ, hiển thị form
                    displayReviewForm();
                }
            }
            
            /**
             * Hiển thị form đánh giá (chưa có review)
             */
            private void displayReviewForm() {
                // Đặt lại trạng thái form
                ratingBar.setRating(5);
                etComment.setText("");
                layoutReviewForm.setVisibility(View.VISIBLE);
                layoutReviewSubmitted.setVisibility(View.GONE);
                
                // Đặt lại trạng thái nút - đảm bảo nó được bật và có text đúng
                btnSubmitReview.setEnabled(true);
                btnSubmitReview.setText("Gửi đánh giá");
                
                // Xóa bất kỳ click listener trước đó để tránh xung đột
                btnSubmitReview.setOnClickListener(null);
                
                // Set submit review button click listener
                btnSubmitReview.setOnClickListener(v -> {
                    int rating = (int) ratingBar.getRating();
                    String comment = etComment.getText().toString().trim();
                    
                    if (rating == 0) {
                        showToast("Vui lòng chọn số sao đánh giá");
                        return;
                    }
                    
                    // Disable button during submission
                    btnSubmitReview.setEnabled(false);
                    btnSubmitReview.setText("Đang gửi...");
                    
                    if (submitListener != null) {
                        int position = getAdapterPosition();
                        if (position == RecyclerView.NO_POSITION) return;
                        
                        OrderItem item = items.get(position);
                        submitListener.onSubmitReview(item, rating, comment, () -> {
                            // On success callback - reload review
                            runOnUiThread(() -> {
                                OrderItem currentItem = items.get(getAdapterPosition());
                                String[] firebaseDocIds = getFirebaseDocumentIds(currentItem);
                                firebaseRepository.getReviewByUserAndProductAndOrder(firebaseDocIds[0], firebaseDocIds[1], firebaseDocIds[2],
                                    new FirebaseRepository.ReviewCallback() {
                                        @Override
                                        public void onSuccess(Review review) {
                                            if (review != null) {
                                                currentReview = review;
                                                displaySubmittedReview(review);
                                            }
                                        }
                                        
                                        @Override
                                        public void onError(Exception e) {
                                            displayReviewForm();
                                        }
                                    });
                            });
                        }, () -> {
                            // On error callback - re-enable button
                            runOnUiThread(() -> {
                                btnSubmitReview.setEnabled(true);
                                btnSubmitReview.setText("Gửi đánh giá");
                            });
                        });
                    }
                });
            }
            
            /**
             * Hiển thị review đã submit (có thể sửa/xóa)
             */
            private void displaySubmittedReview(Review review) {
                if (review == null) {
                    displayReviewForm();
                    return;
                }
                
                // Hiển thị rating và comment đã submit
                ratingBarSubmitted.setRating(review.rating);
                if (review.comment != null && !review.comment.trim().isEmpty()) {
                    tvCommentSubmitted.setText(review.comment);
                    tvCommentSubmitted.setVisibility(View.VISIBLE);
                } else {
                    tvCommentSubmitted.setVisibility(View.GONE);
                }
                
                layoutReviewForm.setVisibility(View.GONE);
                layoutReviewSubmitted.setVisibility(View.VISIBLE);
                
                // Edit button
                btnEditReview.setOnClickListener(v -> {
                    // Chuyển sang form edit với dữ liệu hiện tại
                    ratingBar.setRating(review.rating);
                    etComment.setText(review.comment != null ? review.comment : "");
                    layoutReviewForm.setVisibility(View.VISIBLE);
                    layoutReviewSubmitted.setVisibility(View.GONE);
                    
                    // Reset button state for edit mode
                    btnSubmitReview.setEnabled(true);
                    btnSubmitReview.setText("Cập nhật đánh giá");
                    
                    // Clear previous click listener to avoid conflicts
                    btnSubmitReview.setOnClickListener(null);
                    
                    // Update button click listener for edit mode
                    btnSubmitReview.setOnClickListener(v2 -> {
                        int rating = (int) ratingBar.getRating();
                        String comment = etComment.getText().toString().trim();
                        
                        if (rating == 0) {
                            showToast("Vui lòng chọn số sao đánh giá");
                            return;
                        }
                        
                        btnSubmitReview.setEnabled(false);
                        btnSubmitReview.setText("Đang cập nhật...");
                        
                        if (editListener != null) {
                            int position = getAdapterPosition();
                            if (position == RecyclerView.NO_POSITION) return;
                            
                            OrderItem item = items.get(position);
                            editListener.onEditReview(item, review, rating, comment, () -> {
                                // On success - reload review
                                runOnUiThread(() -> {
                                    int currentPosition = getAdapterPosition();
                                    if (currentPosition == RecyclerView.NO_POSITION || currentPosition >= items.size()) return;
                                    
                                    OrderItem currentItem = items.get(currentPosition);
                                    String[] firebaseDocIds = getFirebaseDocumentIds(currentItem);
                                    firebaseRepository.getReviewByUserAndProductAndOrder(firebaseDocIds[0], firebaseDocIds[1], firebaseDocIds[2],
                                        new FirebaseRepository.ReviewCallback() {
                                            @Override
                                            public void onSuccess(Review updatedReview) {
                                                if (updatedReview != null) {
                                                    currentReview = updatedReview;
                                                    displaySubmittedReview(updatedReview);
                                                }
                                            }
                                            
                                            @Override
                                            public void onError(Exception e) {
                                                displayReviewForm();
                                            }
                                        });
                                });
                            }, () -> {
                                // On error
                                runOnUiThread(() -> {
                                    btnSubmitReview.setEnabled(true);
                                    btnSubmitReview.setText("Cập nhật đánh giá");
                                });
                            });
                        }
                    });
                });
                
                // Delete button
                btnDeleteReview.setOnClickListener(v -> {
                    if (deleteListener != null) {
                        int position = getAdapterPosition();
                        if (position == RecyclerView.NO_POSITION || position >= items.size()) return;
                        
                        OrderItem item = items.get(position);
                        deleteListener.onDeleteReview(item, review, () -> {

                            runOnUiThread(() -> {
                                currentReview = null;
                                btnSubmitReview.setEnabled(true);
                                btnSubmitReview.setText("Gửi đánh giá");

                                displayReviewForm();
                            });
                        }, () -> {

                            runOnUiThread(() -> {
                            });
                        });
                    }
                });
            }
            
            /**
             * Helper method để lấy Firebase document IDs (sử dụng method từ outer class)
             */
            private String[] getFirebaseDocumentIds(OrderItem orderItem) {
                return OrderDetailActivity.this.getFirebaseDocumentIds(orderItem);
            }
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

    private String getStatusText(String status) {
        if (status == null || status.isEmpty()) {
            return "Chờ xác nhận";
        }

        String normalizedStatus = status.toUpperCase();
        
        switch (normalizedStatus) {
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
                return normalizedStatus;
        }
    }

    private String getPaymentMethodText(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isEmpty()) {
            return "Chưa xác định";
        }
        
        switch (paymentMethod.toLowerCase()) {
            case "cod":
                return "Thanh toán khi nhận hàng (COD)";
            case "bank":
                return "Chuyển khoản ngân hàng";
            case "ewallet":
                return "Ví điện tử";
            default:
                return paymentMethod;
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
