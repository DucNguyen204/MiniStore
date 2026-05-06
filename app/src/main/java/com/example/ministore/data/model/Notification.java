package com.example.ministore.data.model;

/**
 * Model đại diện cho thông báo
 */
public class Notification {
    public int id;
    public String firebaseDocumentId;
    public int userId;
    public String userFirebaseDocumentId;
    public String title;
    public String message;
    public String type;
    public boolean isRead;
    public long createdAt;
    public long updatedAt;
    
    public Notification() {}
    
    public Notification(int userId, String title, String message, String type) {
        this.userId = userId;
        this.title = title;
        this.message = message;
        this.type = type;
        this.isRead = false;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }
    
    public Notification(String userFirebaseDocumentId, String title, String message, String type) {
        this.userFirebaseDocumentId = userFirebaseDocumentId;
        this.title = title;
        this.message = message;
        this.type = type;
        this.isRead = false;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }
    
    // ==================== Static methods để tạo các loại thông báo phổ biến ====================
    
    public static Notification createCartNotification(int userId, String productName) {
        return new Notification(
            userId,
            "Đã thêm vào giỏ hàng",
            "Bạn đã thêm \"" + productName + "\" vào giỏ hàng",
            "cart"
        );
    }
    
    public static Notification createOrderNotification(int userId, String orderNumber) {
        return new Notification(
            userId,
            "Đơn hàng mới",
            "Đơn hàng #" + orderNumber + " đã được đặt thành công",
            "order"
        );
    }
    
    public static Notification createOrderStatusNotification(int userId, String orderNumber, String status) {
        return new Notification(
            userId,
            "Cập nhật đơn hàng",
            "Đơn hàng #" + orderNumber + " đã được " + status,
            "order_status"
        );
    }
    
    public static Notification createCartNotification(String userFirebaseDocumentId, String productName) {
        return new Notification(
            userFirebaseDocumentId,
            "Đã thêm vào giỏ hàng",
            "Bạn đã thêm \"" + productName + "\" vào giỏ hàng",
            "cart"
        );
    }
    
    public static Notification createOrderNotification(String userFirebaseDocumentId, String orderNumber) {
        return new Notification(
            userFirebaseDocumentId,
            "Đơn hàng mới",
            "Đơn hàng #" + orderNumber + " đã được đặt thành công",
            "order"
        );
    }
    
    public static Notification createOrderStatusNotification(String userFirebaseDocumentId, String orderNumber, String statusText) {
        return new Notification(
            userFirebaseDocumentId,
            "Cập nhật đơn hàng",
            "Đơn hàng #" + orderNumber + " " + statusText,
            "order_status"
        );
    }
    
    public static Notification createProfileUpdateNotification(String userFirebaseDocumentId) {
        return new Notification(
            userFirebaseDocumentId,
            "Cập nhật thông tin",
            "Thông tin cá nhân của bạn đã được cập nhật thành công",
            "profile"
        );
    }
    
    public static Notification createPasswordChangeNotification(String userFirebaseDocumentId) {
        return new Notification(
            userFirebaseDocumentId,
            "Đổi mật khẩu",
            "Mật khẩu của bạn đã được đổi thành công",
            "password"
        );
    }
}
