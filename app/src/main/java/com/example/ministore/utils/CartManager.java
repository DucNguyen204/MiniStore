package com.example.ministore.utils;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.ministore.data.model.OrderItem;
import java.util.ArrayList;
import java.util.List;

/**
 * Manager quản lý giỏ hàng của người dùng
 * Lưu trữ giỏ hàng trong SharedPreferences (local storage)
 * Hỗ trợ nhiều người dùng - mỗi người dùng có giỏ hàng riêng
 * Tự động gộp sản phẩm cùng kích thước/màu khi thêm vào giỏ
 * Singleton pattern - một instance duy nhất cho toàn bộ app
 */
public class CartManager {
    private static final String PREFS_NAME = "cart_prefs";
    private static CartManager instance;
    private SharedPreferences prefs;
    private List<OrderItem> cartItems;
    private int currentUserId = -1; // Theo dõi ID người dùng hiện tại
    
    private CartManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        cartItems = new ArrayList<>();
    }
    
    /**
     * Khởi tạo giỏ hàng cho một người dùng cụ thể
     */
    public void initializeForUser(int userId) {
        if (currentUserId != userId) {
            // Người dùng đã thay đổi, xóa giỏ hàng cũ và tải giỏ hàng của người dùng mới
            currentUserId = userId;
            cartItems = loadCartItems(userId);
        }
    }
    
    public static synchronized CartManager getInstance(Context context) {
        if (instance == null) {
            instance = new CartManager(context.getApplicationContext());
        }
        return instance;
    }
    
    public void addToCart(OrderItem item) {
        if (currentUserId <= 0) {
            android.util.Log.w("CartManager", "Cannot add to cart: No user logged in");
            return;
        }
        
        // Kiểm tra xem sản phẩm đã tồn tại trong giỏ hàng chưa - so sánh theo sản phẩm VÀ kích thước/màu
        for (OrderItem existingItem : cartItems) {
            if (isSameProduct(item, existingItem) && isSameSizeAndColor(item, existingItem)) {
                // Cùng sản phẩm với cùng kích thước/màu - gộp số lượng
                existingItem.quantity += item.quantity;
                existingItem.totalPrice = existingItem.quantity * existingItem.unitPrice;
                saveCartItems(currentUserId);
                return;
            }
            // Cùng sản phẩm nhưng khác kích thước/màu - coi như mục khác, tiếp tục thêm mới
        }
        
        // Thêm mục mới vào giỏ hàng (sản phẩm mới hoặc cùng sản phẩm nhưng khác kích thước/màu)
        cartItems.add(item);
        saveCartItems(currentUserId);
    }
    
    /**
     * Xóa sản phẩm khỏi giỏ hàng
     * @param item Mục sản phẩm cần xóa
     */
    public void removeFromCart(OrderItem item) {
        cartItems.remove(item);
        if (currentUserId > 0) {
            saveCartItems(currentUserId);
        }
    }
    
    /**
     * Cập nhật số lượng sản phẩm trong giỏ hàng
     * @param item Mục sản phẩm cần cập nhật
     * @param newQuantity Số lượng mới
     */
    public void updateCartItem(OrderItem item, int newQuantity) {
        updateCartItem(item, newQuantity, null, null);
    }
    
    /**
     * Cập nhật số lượng, kích thước và màu sắc của sản phẩm trong giỏ hàng
     * @param item Mục sản phẩm cần cập nhật
     * @param newQuantity Số lượng mới
     * @param newSize Kích thước mới (có thể null)
     * @param newColor Màu sắc mới (có thể null)
     */
    public void updateCartItem(OrderItem item, int newQuantity, String newSize, String newColor) {
        for (OrderItem existingItem : cartItems) {
            // So sánh theo sản phẩm VÀ kích thước/màu để tìm khớp chính xác
            if (isSameProduct(item, existingItem) && isSameSizeAndColor(item, existingItem)) {
                existingItem.quantity = newQuantity;
                existingItem.totalPrice = newQuantity * existingItem.unitPrice;
                // Cập nhật kích thước và màu nếu được cung cấp
                if (newSize != null && !newSize.isEmpty()) {
                    existingItem.size = newSize;
                }
                if (newColor != null && !newColor.isEmpty()) {
                    existingItem.color = newColor;
                }
                if (currentUserId > 0) {
                    saveCartItems(currentUserId);
                }
                return;
            }
        }
    }
    
    /**
     * Cập nhật mục giỏ hàng theo vị trí (hiệu quả và chính xác hơn)
     */
    public void updateCartItemByPosition(int position, int newQuantity, String newSize, String newColor) {
        if (position >= 0 && position < cartItems.size()) {
            OrderItem item = cartItems.get(position);
            item.quantity = newQuantity;
            item.totalPrice = newQuantity * item.unitPrice;
            // Cập nhật kích thước và màu nếu được cung cấp
            if (newSize != null && !newSize.isEmpty()) {
                item.size = newSize;
            }
            if (newColor != null && !newColor.isEmpty()) {
                item.color = newColor;
            }
            if (currentUserId > 0) {
                saveCartItems(currentUserId);
            }
        }
    }
    
    /**
     * Phương thức helper để kiểm tra xem hai mục có cùng sản phẩm không
     */
    private boolean isSameProduct(OrderItem item1, OrderItem item2) {
        // So sánh theo firebaseDocumentId trước (đáng tin cậy hơn), sau đó dự phòng bằng productId
        if (item1.productFirebaseDocumentId != null && !item1.productFirebaseDocumentId.isEmpty() &&
            item2.productFirebaseDocumentId != null && !item2.productFirebaseDocumentId.isEmpty()) {
            return item2.productFirebaseDocumentId.equals(item1.productFirebaseDocumentId);
        } else if (item1.productId > 0 && item2.productId > 0) {
            return item2.productId == item1.productId;
        }
        return false;
    }
    
    /**
     * Phương thức helper để kiểm tra xem hai mục có cùng kích thước và màu không
     */
    private boolean isSameSizeAndColor(OrderItem item1, OrderItem item2) {
        boolean sameSize = (item1.size == null && item2.size == null) ||
                          (item1.size != null && item1.size.equals(item2.size));
        boolean sameColor = (item1.color == null && item2.color == null) ||
                           (item1.color != null && item1.color.equals(item2.color));
        return sameSize && sameColor;
    }
    
    /**
     * Lấy danh sách tất cả mục trong giỏ hàng
     * @return Danh sách mục giỏ hàng (bản sao để tránh thay đổi trực tiếp)
     */
    public List<OrderItem> getCartItems() {
        return new ArrayList<>(cartItems);
    }
    
    /**
     * Xóa toàn bộ giỏ hàng
     */
    public void clearCart() {
        cartItems.clear();
        if (currentUserId > 0) {
            saveCartItems(currentUserId);
        }
    }
    
    /**
     * Thay thế tất cả mục giỏ hàng bằng danh sách mới (dùng khi đồng bộ từ Firebase)
     */
    public void replaceCartItems(List<OrderItem> newItems) {
        if (newItems == null) {
            newItems = new ArrayList<>();
        }
        cartItems.clear();
        cartItems.addAll(newItems);
        if (currentUserId > 0) {
            saveCartItems(currentUserId);
        }
    }
    
    /**
     * Xóa giỏ hàng cho một người dùng cụ thể (khi đăng xuất)
     */
    public void clearCartForUser(int userId) {
        SharedPreferences.Editor editor = prefs.edit();
        String userKey = "cart_count_user_" + userId;
        int count = prefs.getInt(userKey, 0);
        
        // Xóa tất cả mục cho người dùng này
        for (int i = 0; i < count; i++) {
            String prefix = "cart_item_user_" + userId + "_" + i + "_";
            editor.remove(prefix + "product_id");
            editor.remove(prefix + "quantity");
            editor.remove(prefix + "unit_price");
            editor.remove(prefix + "total_price");
        }
        editor.remove(userKey);
        editor.apply();
    }
    
    public int getCartItemCount() {
        int totalCount = 0;
        for (OrderItem item : cartItems) {
            totalCount += item.quantity;
        }
        return totalCount;
    }
    
    public double getCartTotal() {
        double total = 0;
        for (OrderItem item : cartItems) {
            total += item.totalPrice;
        }
        return total;
    }
    
    private void saveCartItems(int userId) {
        if (userId <= 0) {
            android.util.Log.w("CartManager", "Cannot save cart: Invalid userId");
            return;
        }
        
        // Lưu các mục giỏ hàng với key riêng cho từng người dùng
        SharedPreferences.Editor editor = prefs.edit();
        String userKey = "cart_count_user_" + userId;
        editor.putInt(userKey, cartItems.size());
        
        for (int i = 0; i < cartItems.size(); i++) {
            OrderItem item = cartItems.get(i);
            String prefix = "cart_item_user_" + userId + "_" + i + "_";
            editor.putInt(prefix + "product_id", item.productId);
            // Lưu Firebase document ID nếu có
            if (item.productFirebaseDocumentId != null && !item.productFirebaseDocumentId.isEmpty()) {
                editor.putString(prefix + "product_firebase_doc_id", item.productFirebaseDocumentId);
            }
            editor.putInt(prefix + "quantity", item.quantity);
            editor.putFloat(prefix + "unit_price", (float) item.unitPrice);
            editor.putFloat(prefix + "total_price", (float) item.totalPrice);
            // Lưu kích thước và màu nếu có
            if (item.size != null && !item.size.isEmpty()) {
                editor.putString(prefix + "size", item.size);
            }
            if (item.color != null && !item.color.isEmpty()) {
                editor.putString(prefix + "color", item.color);
            }
        }
        
        editor.apply();
    }
    
    private List<OrderItem> loadCartItems(int userId) {
        List<OrderItem> items = new ArrayList<>();
        if (userId <= 0) {
            android.util.Log.w("CartManager", "Cannot load cart: Invalid userId");
            return items;
        }
        
        String userKey = "cart_count_user_" + userId;
        int count = prefs.getInt(userKey, 0);
        
        for (int i = 0; i < count; i++) {
            String prefix = "cart_item_user_" + userId + "_" + i + "_";
            if (prefs.contains(prefix + "product_id")) {
                OrderItem item = new OrderItem();
                item.productId = prefs.getInt(prefix + "product_id", 0);
                // Tải Firebase document ID nếu có
                item.productFirebaseDocumentId = prefs.getString(prefix + "product_firebase_doc_id", null);
                item.quantity = prefs.getInt(prefix + "quantity", 1);
                item.unitPrice = prefs.getFloat(prefix + "unit_price", 0.0f);
                item.totalPrice = prefs.getFloat(prefix + "total_price", 0.0f);
                // Tải kích thước và màu nếu có
                item.size = prefs.getString(prefix + "size", null);
                item.color = prefs.getString(prefix + "color", null);
                items.add(item);
            }
        }
        
        return items;
    }
}
