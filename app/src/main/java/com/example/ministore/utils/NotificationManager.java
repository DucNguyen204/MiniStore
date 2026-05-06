package com.example.ministore.utils;

import android.content.Context;
import com.example.ministore.data.model.Notification;
import com.example.ministore.data.repository.FirebaseRepository;
import java.util.List;

/**
 * Manager quản lý thông báo của người dùng
 * Chức năng: tạo các loại thông báo (giỏ hàng, đơn hàng, thanh toán, v.v.)
 * Lưu trữ thông báo trên Firebase Firestore
 * Singleton pattern - một instance duy nhất cho toàn bộ app
 */
public class NotificationManager {
    private static NotificationManager instance;
    private Context context;
    private SessionManager sessionManager;
    private FirebaseRepository firebaseRepository;
    
    private NotificationManager(Context context) {
        this.context = context.getApplicationContext();
        this.sessionManager = new SessionManager(this.context);
        this.firebaseRepository = FirebaseRepository.getInstance();
    }
    
    public static synchronized NotificationManager getInstance(Context context) {
        if (instance == null) {
            instance = new NotificationManager(context);
        }
        return instance;
    }
    
    /**
     * Kiểm tra xem người dùng đã đăng nhập chưa
     */
    private boolean isLoggedIn() {
        return sessionManager.isLoggedIn();
    }
    
    /**
     * Tạo thông báo khi thêm sản phẩm vào giỏ hàng
     * @param productName Tên sản phẩm
     */
    public void createCartNotification(String productName) {
        createCartNotification(null, productName);
    }
    
    /**
     * Tạo thông báo khi thêm sản phẩm vào giỏ hàng (với userFirebaseDocId)
     * @param userFirebaseDocId Firebase document ID của người dùng
     * @param productName Tên sản phẩm
     */
    public void createCartNotification(String userFirebaseDocId, String productName) {
        try {
            if (!isLoggedIn()) {
                android.util.Log.d("NotificationManager", "User not logged in, skip notification");
                return;
            }
            
            String userDocId = userFirebaseDocId;
            if (userDocId == null || userDocId.isEmpty()) {
                // Thử lấy từ session nếu không được cung cấp
                android.util.Log.w("NotificationManager", "User Firebase document ID not provided for cart notification");
                return;
            }
            
            Notification notification = Notification.createCartNotification(userDocId, productName);
            firebaseRepository.createNotification(notification, new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("NotificationManager", "Cart notification created successfully");
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("NotificationManager", "Error creating cart notification", e);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in createCartNotification", e);
        }
    }
    
    /**
     * Tạo thông báo khi thanh toán thành công
     * @param orderNumber Mã đơn hàng
     * @param totalAmount Tổng tiền thanh toán
     */
    public void createPaymentNotification(String orderNumber, double totalAmount) {
        createPaymentNotification(null, orderNumber, totalAmount);
    }
    
    /**
     * Tạo thông báo khi thanh toán thành công (với userFirebaseDocId)
     * @param userFirebaseDocId Firebase document ID của người dùng
     * @param orderNumber Mã đơn hàng
     * @param totalAmount Tổng tiền thanh toán
     */
    public void createPaymentNotification(String userFirebaseDocId, String orderNumber, double totalAmount) {
        try {
            if (!isLoggedIn()) {
                android.util.Log.d("NotificationManager", "User not logged in, skip notification");
                return;
            }
            
            String userDocId = userFirebaseDocId;
            if (userDocId == null || userDocId.isEmpty()) {
                android.util.Log.w("NotificationManager", "User Firebase document ID not provided for payment notification");
                return;
            }
            
            Notification notification = new Notification(
                userDocId,
                "Thanh toán thành công",
                "Đơn hàng #" + orderNumber + " đã được thanh toán thành công với số tiền " + com.example.ministore.utils.CurrencyFormat.format(totalAmount),
                "payment"
            );
            
            firebaseRepository.createNotification(notification, new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("NotificationManager", "Payment notification created successfully");
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("NotificationManager", "Error creating payment notification", e);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in createPaymentNotification", e);
        }
    }
    
    /**
     * Tạo thông báo khi cập nhật trạng thái đơn hàng
     * @param orderNumber Mã đơn hàng
     * @param status Trạng thái đơn hàng (PENDING, CONFIRMED, DELIVERED, CANCELLED)
     */
    public void createOrderStatusNotification(String orderNumber, String status) {
        createOrderStatusNotification(null, orderNumber, status);
    }
    
    /**
     * Tạo thông báo khi cập nhật trạng thái đơn hàng (với userFirebaseDocId)
     * @param userFirebaseDocId Firebase document ID của người dùng
     * @param orderNumber Mã đơn hàng
     * @param status Trạng thái đơn hàng (PENDING, CONFIRMED, DELIVERED, CANCELLED)
     */
    public void createOrderStatusNotification(String userFirebaseDocId, String orderNumber, String status) {
        try {
            if (!isLoggedIn()) {
                android.util.Log.d("NotificationManager", "User not logged in, skip notification");
                return;
            }
            
            String userDocId = userFirebaseDocId;
            if (userDocId == null || userDocId.isEmpty()) {
                android.util.Log.w("NotificationManager", "User Firebase document ID not provided for order status notification");
                return;
            }
            
            String statusText = getStatusText(status);
            Notification notification = Notification.createOrderStatusNotification(userDocId, orderNumber, statusText);
            
            firebaseRepository.createNotification(notification, new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("NotificationManager", "Order status notification created successfully");
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("NotificationManager", "Error creating order status notification", e);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in createOrderStatusNotification", e);
        }
    }
    
    /**
     * Tạo thông báo khi đặt hàng
     * @param orderNumber Mã đơn hàng
     */
    public void createOrderPlacedNotification(String orderNumber) {
        createOrderPlacedNotification(null, orderNumber);
    }
    
    /**
     * Tạo thông báo khi đặt hàng (với userFirebaseDocId)
     * @param userFirebaseDocId Firebase document ID của người dùng
     * @param orderNumber Mã đơn hàng
     */
    public void createOrderPlacedNotification(String userFirebaseDocId, String orderNumber) {
        try {
            if (!isLoggedIn()) {
                android.util.Log.d("NotificationManager", "User not logged in, skip notification");
                return;
            }
            
            String userDocId = userFirebaseDocId;
            if (userDocId == null || userDocId.isEmpty()) {
                android.util.Log.w("NotificationManager", "User Firebase document ID not provided for order placed notification");
                return;
            }
            
            Notification notification = Notification.createOrderNotification(userDocId, orderNumber);
            firebaseRepository.createNotification(notification, new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("NotificationManager", "Order placed notification created successfully");
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("NotificationManager", "Error creating order placed notification", e);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in createOrderPlacedNotification", e);
        }
    }
    
    /**
     * Tạo thông báo khi cập nhật hồ sơ
     * @param userFirebaseDocId Firebase document ID của người dùng
     */
    public void createProfileUpdateNotification(String userFirebaseDocId) {
        try {
            if (!isLoggedIn()) {
                android.util.Log.d("NotificationManager", "User not logged in, skip notification");
                return;
            }
            
            if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
                android.util.Log.w("NotificationManager", "User Firebase document ID not provided for profile update notification");
                return;
            }
            
            Notification notification = Notification.createProfileUpdateNotification(userFirebaseDocId);
            firebaseRepository.createNotification(notification, new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("NotificationManager", "Profile update notification created successfully");
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("NotificationManager", "Error creating profile update notification", e);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in createProfileUpdateNotification", e);
        }
    }
    
    /**
     * Tạo thông báo khi đổi mật khẩu
     * @param userFirebaseDocId Firebase document ID của người dùng
     */
    public void createPasswordChangeNotification(String userFirebaseDocId) {
        try {
            if (!isLoggedIn()) {
                android.util.Log.d("NotificationManager", "User not logged in, skip notification");
                return;
            }
            
            if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
                android.util.Log.w("NotificationManager", "User Firebase document ID not provided for password change notification");
                return;
            }
            
            Notification notification = Notification.createPasswordChangeNotification(userFirebaseDocId);
            firebaseRepository.createNotification(notification, new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("NotificationManager", "Password change notification created successfully");
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("NotificationManager", "Error creating password change notification", e);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in createPasswordChangeNotification", e);
        }
    }
    
    // Lấy tất cả thông báo cho người dùng hiện tại
    public void getAllNotifications(String userFirebaseDocId, FirebaseRepository.NotificationsCallback callback) {
        try {
            if (!isLoggedIn()) {
                callback.onSuccess(new java.util.ArrayList<>());
                return;
            }
            
            if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
                callback.onError(new IllegalArgumentException("User Firebase document ID cannot be null or empty"));
                return;
            }
            
            firebaseRepository.getNotificationsByUser(userFirebaseDocId, callback);
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in getAllNotifications", e);
            callback.onError(e);
        }
    }
    
    // Lấy số lượng thông báo chưa đọc
    public void getUnreadCount(String userFirebaseDocId, FirebaseRepository.IntegerCallback callback) {
        try {
            if (!isLoggedIn()) {
                callback.onSuccess(0);
                return;
            }
            
            if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
                callback.onSuccess(0);
                return;
            }
            
            firebaseRepository.getUnreadNotificationCount(userFirebaseDocId, callback);
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in getUnreadCount", e);
            callback.onSuccess(0);
        }
    }
    
    // Đánh dấu thông báo là đã đọc
    public void markAsRead(String notificationId, FirebaseRepository.VoidCallback callback) {
        try {
            if (!isLoggedIn()) {
                if (callback != null) callback.onError(new IllegalStateException("User not logged in"));
                return;
            }
            
            if (notificationId == null || notificationId.isEmpty()) {
                if (callback != null) callback.onError(new IllegalArgumentException("Notification ID cannot be null or empty"));
                return;
            }
            
            firebaseRepository.markNotificationAsRead(notificationId, callback);
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in markAsRead", e);
            if (callback != null) callback.onError(e);
        }
    }
    
    // Đánh dấu tất cả thông báo là đã đọc
    public void markAllAsRead(String userFirebaseDocId, FirebaseRepository.VoidCallback callback) {
        try {
            if (!isLoggedIn()) {
                if (callback != null) callback.onError(new IllegalStateException("User not logged in"));
                return;
            }
            
            if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
                if (callback != null) callback.onError(new IllegalArgumentException("User Firebase document ID cannot be null or empty"));
                return;
            }
            
            firebaseRepository.markAllNotificationsAsRead(userFirebaseDocId, callback);
        } catch (Exception e) {
            android.util.Log.e("NotificationManager", "Error in markAllAsRead", e);
            if (callback != null) callback.onError(e);
        }
    }
    
    private String getStatusText(String status) {
        if (status == null) return "";
        
        switch (status.toUpperCase()) {
            case "PENDING":
                return "chờ xử lý";
            case "CONFIRMED":
                return "xác nhận";
            case "SHIPPING":
                return "đang giao hàng";
            case "DELIVERED":
                return "giao thành công";
            case "CANCELLED":
                return "đã hủy";
            default:
                return status.toLowerCase();
        }
    }
}
