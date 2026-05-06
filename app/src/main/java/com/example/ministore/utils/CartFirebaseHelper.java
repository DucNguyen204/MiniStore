package com.example.ministore.utils;

import android.util.Log;
import com.example.ministore.data.model.OrderItem;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Helper class để quản lý giỏ hàng trên Firebase
 * Cấu trúc: Collection "carts" -> Document (userFirebaseDocumentId) -> Fields: items (array), createdAt, updatedAt
 */
public class CartFirebaseHelper {
    private static final String TAG = "CartFirebaseHelper";
    private static final String COLLECTION_CARTS = "carts";
    
    private FirebaseFirestore db;
    
    public CartFirebaseHelper() {
        db = FirebaseFirestore.getInstance();
    }
    
    /**
     * Lưu toàn bộ giỏ hàng lên Firebase
     * @param userFirebaseDocumentId ID của user trong Firebase (sẽ là document ID)
     * @param cartItems Danh sách items trong giỏ hàng
     * @param callback Callback khi hoàn thành
     */
    public void saveCartToFirebase(String userFirebaseDocumentId, List<OrderItem> cartItems, 
                                    VoidCallback callback) {
        if (userFirebaseDocumentId == null || userFirebaseDocumentId.isEmpty()) {
            Log.w(TAG, "Cannot save cart: userFirebaseDocumentId is null or empty");
            if (callback != null) callback.onError(new IllegalArgumentException("userFirebaseDocumentId is required"));
            return;
        }
        
        final List<OrderItem> finalCartItems = cartItems != null ? cartItems : new ArrayList<>();
        
        Log.d(TAG, "Saving cart to Firebase - Collection: " + COLLECTION_CARTS + ", Document: " + userFirebaseDocumentId + ", Items: " + finalCartItems.size());
        
        // Tham chiếu đến document giỏ hàng trong collection "carts"
        DocumentReference cartRef = db.collection(COLLECTION_CARTS)
                .document(userFirebaseDocumentId);
        
        // Kiểm tra xem document có tồn tại không để thiết lập createdAt
        cartRef.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                DocumentSnapshot cartDoc = task.getResult();
                boolean isNewDocument = !cartDoc.exists();
                
                // Chuẩn bị dữ liệu giỏ hàng
                Map<String, Object> cartData = new HashMap<>();
                cartData.put("userFirebaseDocumentId", userFirebaseDocumentId);
                // Sử dụng đối tượng Date - Firestore sẽ tự động chuyển đổi thành Timestamp
                cartData.put("updatedAt", new Date());
                
                if (isNewDocument) {
                    cartData.put("createdAt", new Date());
                    Log.d(TAG, "Creating new cart document for user: " + userFirebaseDocumentId);
                } else {
                    Log.d(TAG, "Updating existing cart document for user: " + userFirebaseDocumentId);
                }
                
                // Chuyển đổi danh sách OrderItem thành List<Map> cho mảng Firestore
                List<Map<String, Object>> itemsArray = new ArrayList<>();
                for (OrderItem item : finalCartItems) {
                    Map<String, Object> itemMap = new HashMap<>();
                    itemMap.put("productFirebaseDocumentId", item.productFirebaseDocumentId != null 
                            ? item.productFirebaseDocumentId : "");
                    itemMap.put("productId", item.productId);
                    itemMap.put("quantity", item.quantity);
                    itemMap.put("unitPrice", item.unitPrice);
                    itemMap.put("totalPrice", item.totalPrice);
                    // Lưu kích thước và màu nếu có
                    if (item.size != null && !item.size.isEmpty()) {
                        itemMap.put("size", item.size);
                    }
                    if (item.color != null && !item.color.isEmpty()) {
                        itemMap.put("color", item.color);
                    }
                    itemsArray.add(itemMap);
                }
                
                cartData.put("items", itemsArray);
                
                // Lưu vào Firestore
                cartRef.set(cartData, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Cart saved to Firebase successfully - Collection: " + COLLECTION_CARTS + ", Document: " + userFirebaseDocumentId);
                            if (callback != null) callback.onSuccess();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error saving cart to Firebase", e);
                            if (callback != null) callback.onError(e);
                        });
            } else {
                Log.e(TAG, "Error checking cart document", task.getException());
                if (callback != null) callback.onError(task.getException());
            }
        });
    }
    
    /**
     * Load giỏ hàng từ Firebase
     * @param userFirebaseDocumentId ID của user (document ID trong collection carts)
     * @param callback Callback trả về danh sách items
     */
    public void loadCartFromFirebase(String userFirebaseDocumentId, CartItemsCallback callback) {
        if (userFirebaseDocumentId == null || userFirebaseDocumentId.isEmpty()) {
            Log.w(TAG, "Cannot load cart: userFirebaseDocumentId is null or empty");
            if (callback != null) callback.onSuccess(new ArrayList<>());
            return;
        }
        
        Log.d(TAG, "Loading cart from Firebase - Collection: " + COLLECTION_CARTS + ", Document: " + userFirebaseDocumentId);
        
        DocumentReference cartRef = db.collection(COLLECTION_CARTS)
                .document(userFirebaseDocumentId);
        
        cartRef.get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        DocumentSnapshot cartDoc = task.getResult();
                        if (cartDoc.exists()) {
                            List<OrderItem> items = new ArrayList<>();
                            
                            // Lấy mảng items từ document
                            Object itemsObj = cartDoc.get("items");
                            if (itemsObj instanceof List) {
                                @SuppressWarnings("unchecked")
                                List<Map<String, Object>> itemsList = (List<Map<String, Object>>) itemsObj;
                                
                                for (Map<String, Object> itemMap : itemsList) {
                                    OrderItem item = mapToOrderItem(itemMap);
                                    if (item != null) {
                                        items.add(item);
                                    }
                                }
                            }
                            
                            Log.d(TAG, "Loaded " + items.size() + " items from Firebase - Collection: " + COLLECTION_CARTS + ", Document: " + userFirebaseDocumentId);
                            if (callback != null) callback.onSuccess(items);
                        } else {
                            Log.d(TAG, "Cart document does not exist for user: " + userFirebaseDocumentId);
                            if (callback != null) callback.onSuccess(new ArrayList<>());
                        }
                    } else {
                        Log.e(TAG, "Error loading cart from Firebase", task.getException());
                        if (callback != null) callback.onError(task.getException());
                    }
                });
    }
    
    /**
     * Xóa giỏ hàng của user (khi logout hoặc clear cart)
     */
    public void deleteCart(String userFirebaseDocumentId, VoidCallback callback) {
        if (userFirebaseDocumentId == null || userFirebaseDocumentId.isEmpty()) {
            Log.w(TAG, "Cannot delete cart: userFirebaseDocumentId is null or empty");
            if (callback != null) callback.onSuccess();
            return;
        }
        
        Log.d(TAG, "Deleting cart from Firebase - Collection: " + COLLECTION_CARTS + ", Document: " + userFirebaseDocumentId);
        
        DocumentReference cartRef = db.collection(COLLECTION_CARTS)
                .document(userFirebaseDocumentId);
        
        cartRef.delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Cart deleted from Firebase successfully");
                    if (callback != null) callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting cart from Firebase", e);
                    if (callback != null) callback.onError(e);
                });
    }
    
    /**
     * Chuyển đổi Map thành OrderItem
     */
    private OrderItem mapToOrderItem(Map<String, Object> itemMap) {
        try {
            OrderItem item = new OrderItem();
            
            // Phân tích productFirebaseDocumentId
            Object productDocIdObj = itemMap.get("productFirebaseDocumentId");
            if (productDocIdObj instanceof String) {
                item.productFirebaseDocumentId = (String) productDocIdObj;
            }
            
            // Phân tích productId
            Object productIdObj = itemMap.get("productId");
            if (productIdObj instanceof Long) {
                item.productId = ((Long) productIdObj).intValue();
            } else if (productIdObj instanceof Number) {
                item.productId = ((Number) productIdObj).intValue();
            }
            
            // Phân tích quantity
            Object quantityObj = itemMap.get("quantity");
            if (quantityObj instanceof Long) {
                item.quantity = ((Long) quantityObj).intValue();
            } else if (quantityObj instanceof Number) {
                item.quantity = ((Number) quantityObj).intValue();
            }
            
            // Phân tích unitPrice
            Object unitPriceObj = itemMap.get("unitPrice");
            if (unitPriceObj instanceof Double) {
                item.unitPrice = (Double) unitPriceObj;
            } else if (unitPriceObj instanceof Number) {
                item.unitPrice = ((Number) unitPriceObj).doubleValue();
            }
            
            // Phân tích totalPrice
            Object totalPriceObj = itemMap.get("totalPrice");
            if (totalPriceObj instanceof Double) {
                item.totalPrice = (Double) totalPriceObj;
            } else if (totalPriceObj instanceof Number) {
                item.totalPrice = ((Number) totalPriceObj).doubleValue();
            }
            
            // Phân tích size
            Object sizeObj = itemMap.get("size");
            if (sizeObj instanceof String) {
                item.size = (String) sizeObj;
            }
            
            // Phân tích color
            Object colorObj = itemMap.get("color");
            if (colorObj instanceof String) {
                item.color = (String) colorObj;
            }
            
            return item;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing cart item from map", e);
            return null;
        }
    }
    
    // ==================== CALLBACK INTERFACES ====================
    
    public interface VoidCallback {
        void onSuccess();
        void onError(Exception e);
    }
    
    public interface CartItemsCallback {
        void onSuccess(List<OrderItem> items);
        void onError(Exception e);
    }
}
