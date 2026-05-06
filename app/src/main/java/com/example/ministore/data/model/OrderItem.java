package com.example.ministore.data.model;

/**
 * Model đại diện cho một sản phẩm trong đơn hàng
 */
public class OrderItem {
    public String firebaseDocumentId;
    public int orderId;
    public String orderFirebaseDocumentId;
    public int productId;
    public String productFirebaseDocumentId;
    public int quantity;
    public double unitPrice;
    public double totalPrice;
    public String size;
    public String color;
    public long createdAt;
    
    public OrderItem() {}
    
    public OrderItem(int orderId, int productId, int quantity, double unitPrice) {
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.totalPrice = quantity * unitPrice;
        this.createdAt = System.currentTimeMillis();
    }
}
