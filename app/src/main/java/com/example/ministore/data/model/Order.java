package com.example.ministore.data.model;

/**
 * Model đại diện cho đơn hàng
 */
public class Order {
    public int id;
    public String firebaseDocumentId;
    public String userFirebaseDocumentId;
    public int userId;
    public String orderNumber;
    public double totalAmount;
    public String status;
    public String paymentStatus;
    public int shippingAddressId;
    public String paymentMethod;
    public String notes;
    public long orderDate;
    public long createdAt;
    public long updatedAt;
    
    public Order() {}
    
    public Order(int userId, String orderNumber, double totalAmount, int shippingAddressId, String paymentMethod) {
        this.userId = userId;
        this.orderNumber = orderNumber;
        this.totalAmount = totalAmount;
        this.shippingAddressId = shippingAddressId;
        this.paymentMethod = paymentMethod;
        this.status = "PENDING";
        this.paymentStatus = "UNPAID";
        this.orderDate = System.currentTimeMillis();
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }
}
