package com.example.ministore.ui.customer;

import android.content.Intent;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.ui.customer.adapter.CartItemAdapter;
import com.example.ministore.ui.customer.dialog.EditCartItemDialog;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.ui.auth.LoginActivity;
import com.example.ministore.utils.CartManager;
import com.example.ministore.utils.CartFirebaseHelper;
import com.example.ministore.utils.CurrencyFormat;

import java.util.ArrayList;
import java.util.List;
import android.os.Handler;
import android.os.Looper;

/**
 * Activity hiển thị giỏ hàng của khách hàng
 * Chức năng: xem sản phẩm trong giỏ, tăng/giảm số lượng, chỉnh sửa, xóa sản phẩm
 * Tự động đồng bộ với Firebase khi có thay đổi (sử dụng debounce để tối ưu)
 * Điều hướng đến trang thanh toán khi người dùng nhấn "Thanh toán"
 */
public class CartActivity extends BaseActivity {
    
    private Toolbar toolbar;
    private RecyclerView rvCartItems;
    private TextView tvTotalAmount;
    private Button btnCheckout;
    
    private CartItemAdapter cartItemAdapter;
    private List<OrderItem> cartItems;
    private CartManager cartManager;
    private CartFirebaseHelper cartFirebaseHelper;
    
    // Handler debounce cho đồng bộ Firebase
    private Handler syncHandler = new Handler(Looper.getMainLooper());
    private Runnable syncRunnable;
    private static final long SYNC_DEBOUNCE_DELAY = 500; // Thời gian trễ debounce: 500ms
    
    @Override
    protected void setupUI() {
        // Kiểm tra người dùng đã đăng nhập chưa
        if (!isLoggedIn()) {
            // Người dùng chưa đăng nhập, chuyển hướng đến trang đăng nhập
            showToast("Vui lòng đăng nhập để xem giỏ hàng");
            Intent loginIntent = new Intent(this, LoginActivity.class);
            startActivity(loginIntent);
            finish();
            return;
        }
        
        setContentView(R.layout.customer_activity_cart);
        
        initViews();
        setupToolbar();
        setupRecyclerView();
        setupClickListeners();
        
        // Khởi tạo các manager
        cartManager = CartManager.getInstance(this);
        cartFirebaseHelper = new CartFirebaseHelper();
        
        // Khởi tạo giỏ hàng cho người dùng hiện tại
        int userId = getCurrentUserId();
        if (userId > 0) {
            cartManager.initializeForUser(userId);
        }
        
        loadCartItems();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        rvCartItems = findViewById(R.id.rv_cart_items);
        tvTotalAmount = findViewById(R.id.tv_total_amount);
        btnCheckout = findViewById(R.id.btn_checkout);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Giỏ hàng");
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    private void setupRecyclerView() {
        cartItems = new ArrayList<>();
        cartItemAdapter = new CartItemAdapter(cartItems);
        
        rvCartItems.setLayoutManager(new LinearLayoutManager(this));
        rvCartItems.setAdapter(cartItemAdapter);
        
        cartItemAdapter.setOnCartItemClickListener(new CartItemAdapter.OnCartItemClickListener() {
            @Override
            public void onQuantityChange(OrderItem item, int newQuantity) {
                // Tìm vị trí trước khi cập nhật
                int position = findItemPosition(item);
                
                if (position < 0 || position >= cartItems.size()) {
                    // Không tìm thấy vị trí, dự phòng bằng cách tải lại toàn bộ
                    try {
                        cartManager.updateCartItem(item, newQuantity);
                        cartItems = new ArrayList<>(cartManager.getCartItems());
                        cartItemAdapter.updateCartItems(cartItems);
                        updateCartTotal();
                        debouncedSyncToFirebase();
                    } catch (Exception e) {
                        android.util.Log.e("CartActivity", "Error updating quantity", e);
                        showToast("Có lỗi xảy ra khi cập nhật số lượng");
                        loadCartItems();
                    }
                    return;
                }
                
                try {
                    OrderItem updatedItem = cartItems.get(position);
                    updatedItem.quantity = newQuantity;
                    updatedItem.totalPrice = newQuantity * updatedItem.unitPrice;
                    
                    cartManager.updateCartItemByPosition(position, newQuantity, null, null);
                    
                    cartItemAdapter.notifyItemChanged(position);
                    updateCartTotal();
                    
                    debouncedSyncToFirebase();
                } catch (Exception e) {
                    android.util.Log.e("CartActivity", "Error updating quantity", e);
                    showToast("Có lỗi xảy ra khi cập nhật số lượng");
                    loadCartItems();
                }
            }
            
            @Override
            public void onRemoveItem(OrderItem item) {
                try {
                    int position = findItemPosition(item);
                    cartManager.removeFromCart(item);
                    loadCartItems(); // Tải lại từ CartManager
                    syncCartToFirebase();
                    showToast("Đã xóa sản phẩm khỏi giỏ hàng");
                } catch (Exception e) {
                    android.util.Log.e("CartActivity", "Error removing item", e);
                    showToast("Có lỗi xảy ra khi xóa sản phẩm");
                    loadCartItems();
                }
            }
            
            @Override
            public void onEditItem(OrderItem item) {
                showEditCartItemDialog(item);
            }
        });
    }
    
    private void setupClickListeners() {
        btnCheckout.setOnClickListener(v -> proceedToCheckout());
    }
    
    /**
     * Tải các mục giỏ hàng từ CartManager và hiển thị
     * Đảm bảo giỏ hàng đã được khởi tạo cho người dùng hiện tại trước khi tải
     */
    private void loadCartItems() {
        try {
            // Đảm bảo giỏ hàng đã được khởi tạo cho người dùng hiện tại
            int userId = getCurrentUserId();
            if (userId > 0) {
                cartManager.initializeForUser(userId);
            }
            
            // Tải các mục giỏ hàng từ CartManager
            cartItems = cartManager.getCartItems();
            if (cartItems == null) {
                cartItems = new ArrayList<>();
            }
            cartItemAdapter.updateCartItems(cartItems);
            updateCartTotal();
        } catch (Exception e) {
            android.util.Log.e("CartActivity", "Error loading cart items", e);
            cartItems = new ArrayList<>();
            cartItemAdapter.updateCartItems(cartItems);
            updateCartTotal();
            showToast("Có lỗi xảy ra khi tải giỏ hàng");
        }
    }
    
    /**
     * Cập nhật tổng tiền giỏ hàng và trạng thái nút thanh toán
     * Tính tổng từ tất cả các mục trong giỏ hàng
     */
    private void updateCartTotal() {
        try {
            double totalAmount = 0;
            if (cartItems != null) {
                for (OrderItem item : cartItems) {
                    if (item != null && item.totalPrice > 0) {
                        totalAmount += item.totalPrice;
                    }
                }
            }
            
            tvTotalAmount.setText("Tổng cộng: " + CurrencyFormat.format(totalAmount));
            
            // Bật/tắt nút thanh toán
            boolean isEmpty = cartItems == null || cartItems.isEmpty();
            btnCheckout.setEnabled(!isEmpty);
            btnCheckout.setText(isEmpty ? "Giỏ hàng trống" : "Thanh toán");
        } catch (Exception e) {
            android.util.Log.e("CartActivity", "Error updating cart total", e);
            tvTotalAmount.setText("Tổng cộng: 0 ₫");
            btnCheckout.setEnabled(false);
            btnCheckout.setText("Giỏ hàng trống");
        }
    }
    
    private void showEditCartItemDialog(OrderItem item) {
        // Tạo bản sao của item để tránh vấn đề tham chiếu
        OrderItem itemCopy = createItemCopy(item);
        final int originalPosition = findItemPosition(item);
        
        EditCartItemDialog dialog = new EditCartItemDialog(this, itemCopy);
        dialog.setOnEditCartItemListener((editedItem, newQuantity, newSize, newColor) -> {
            handleCartItemUpdate(editedItem, newQuantity, newSize, newColor, originalPosition);
        });
        dialog.show();
    }
    

    private OrderItem createItemCopy(OrderItem item) {
        OrderItem copy = new OrderItem();
        copy.productId = item.productId;
        copy.productFirebaseDocumentId = item.productFirebaseDocumentId;
        copy.quantity = item.quantity;
        copy.unitPrice = item.unitPrice;
        copy.totalPrice = item.totalPrice;
        copy.size = item.size;
        copy.color = item.color;
        return copy;
    }
    

    private void handleCartItemUpdate(OrderItem item, int newQuantity, String newSize, String newColor, int originalPosition) {
        // Kiểm tra vị trí
        if (originalPosition < 0 || originalPosition >= cartItems.size()) {
            // Dự phòng: tìm lại vị trí
            originalPosition = findItemPosition(item);
            if (originalPosition < 0) {
                showToast("Không tìm thấy sản phẩm trong giỏ hàng");
                return;
            }
        }
        
        try {
            OrderItem itemToUpdate = cartItems.get(originalPosition);
            itemToUpdate.quantity = newQuantity;
            itemToUpdate.totalPrice = newQuantity * itemToUpdate.unitPrice;
            if (newSize != null && !newSize.isEmpty()) {
                itemToUpdate.size = newSize;
            }
            if (newColor != null && !newColor.isEmpty()) {
                itemToUpdate.color = newColor;
            }

            cartManager.updateCartItemByPosition(originalPosition, newQuantity, newSize, newColor);
            
            cartItemAdapter.notifyItemChanged(originalPosition);
            updateCartTotal();
            
            syncCartToFirebase();
            showToast("Đã cập nhật sản phẩm");
        } catch (Exception e) {
            android.util.Log.e("CartActivity", "Error updating cart item", e);
            showToast("Có lỗi xảy ra khi cập nhật sản phẩm");
            loadCartItems();
        }
    }
    
    /**
     * Find position of an item in cartItems list (compare by product, size, and color)
     */
    private int findItemPosition(OrderItem item) {
        for (int i = 0; i < cartItems.size(); i++) {
            OrderItem cartItem = cartItems.get(i);
            
            boolean isSameProduct = false;
            if (item.productFirebaseDocumentId != null && !item.productFirebaseDocumentId.isEmpty() &&
                cartItem.productFirebaseDocumentId != null && !cartItem.productFirebaseDocumentId.isEmpty()) {
                isSameProduct = cartItem.productFirebaseDocumentId.equals(item.productFirebaseDocumentId);
            } else if (item.productId > 0 && cartItem.productId > 0) {
                isSameProduct = cartItem.productId == item.productId;
            }
            
            if (!isSameProduct) {
                continue;
            }
            
            boolean sameSize = (item.size == null && cartItem.size == null) ||
                              (item.size != null && item.size.equals(cartItem.size));
            
            boolean sameColor = (item.color == null && cartItem.color == null) ||
                               (item.color != null && item.color.equals(cartItem.color));
            
            if (sameSize && sameColor) {
                return i;
            }
        }
        return -1;
    }
    
    /**
     * Debounced sync to Firebase (waits for user to stop making changes)
     */
    private void debouncedSyncToFirebase() {
        if (syncRunnable != null) {
            syncHandler.removeCallbacks(syncRunnable);
        }
        
        syncRunnable = () -> syncCartToFirebase();
        syncHandler.postDelayed(syncRunnable, SYNC_DEBOUNCE_DELAY);
    }
    
    /**
     * Sync cart to Firebase after any update
     */
    private void syncCartToFirebase() {
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
            android.util.Log.w("CartActivity", "Cannot sync cart: User not logged in or no Firebase document ID");
            return;
        }
        
        try {
            List<OrderItem> currentCartItems = cartManager.getCartItems();
            cartFirebaseHelper.saveCartToFirebase(userFirebaseDocId, currentCartItems, new CartFirebaseHelper.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("CartActivity", "Cart synced to Firebase successfully");
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("CartActivity", "Error syncing cart to Firebase", e);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("CartActivity", "Unexpected error in syncCartToFirebase", e);
        }
    }
    
    private void proceedToCheckout() {
        if (cartItems.isEmpty()) {
            showToast("Giỏ hàng trống");
            return;
        }
        
        shouldReloadOnResume = true;
        
        Intent intent = new Intent(this, CheckoutActivity.class);
        intent.putExtra("is_single_product", false); // From cart
        startActivity(intent);
    }
    
    private boolean shouldReloadOnResume = false;
    
    @Override
    protected void onResume() {
        super.onResume();
        if (shouldReloadOnResume) {
            loadCartItems();
            shouldReloadOnResume = false;
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (syncRunnable != null) {
            syncHandler.removeCallbacks(syncRunnable);
        }
    }
}
