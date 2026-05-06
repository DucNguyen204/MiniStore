package com.example.ministore.utils;

import android.util.Log;
import com.example.ministore.data.model.Address;
import com.example.ministore.data.model.Order;
import com.example.ministore.data.model.OrderItem;
import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Service để gửi email thông qua backend API
 */
public class EmailService {
    private static final String TAG = "EmailService";

    // 10.0.2.2 dùng cho Android emulator để kết nối với localhost
    // Với thiết bị thật, dùng IP máy tính (ví dụ: 192.168.1.63)
    private static final String BASE_URL = "http://10.0.2.2:8080/api/email";
    

    public static String getBackendBaseUrl() {
        // Lấy từ BASE_URL và bỏ phần /api/email
        String baseUrl = BASE_URL.replace("/api/email", "");
        return baseUrl;
    }
    
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private final OkHttpClient client = new OkHttpClient();

    /**
     * Gửi email đăng ký tài khoản với đầy đủ thông tin
     */
    public void sendRegistrationEmailDetailed(String email, String username, String fullName, 
                                             String phone, String address, String ward, 
                                             String district, String city, Callback callback) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("username", username);
            json.put("fullName", fullName != null ? fullName : "");
            json.put("phone", phone != null ? phone : "");
            json.put("address", address != null ? address : "");
            json.put("ward", ward != null ? ward : "");
            json.put("district", district != null ? district : "");
            json.put("city", city != null ? city : "");
            
            RequestBody body = RequestBody.create(json.toString(), JSON);
            Request request = new Request.Builder()
                .url(BASE_URL + "/registration-detailed")
                .post(body)
                .build();
            
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Lỗi gửi email đăng ký: " + e.getMessage());
                    if (callback != null) {
                        callback.onFailure(call, e);
                    }
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        Log.d(TAG, "Email đăng ký đã được gửi thành công");
                    } else {
                        Log.e(TAG, "Lỗi gửi email đăng ký. Status: " + response.code());
                    }
                    if (callback != null) {
                        callback.onResponse(call, response);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Lỗi khi tạo request gửi email đăng ký: " + e.getMessage());
            if (callback != null) {
                callback.onFailure(null, new IOException(e));
            }
        }
    }

    /**
     * Gửi email xác nhận đơn hàng chi tiết
     */
    public void sendOrderConfirmationEmail(Order order, String customerEmail, 
                                          String customerName, String customerPhone,
                                          Address shippingAddress, 
                                          List<OrderItem> orderItems,
                                          List<ProductInfo> productInfos,
                                          Callback callback) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", customerEmail);
            json.put("orderNumber", order.orderNumber);
            json.put("orderDate", formatDate(order.orderDate));
            json.put("totalAmount", order.totalAmount);
            json.put("paymentMethod", order.paymentMethod != null ? order.paymentMethod : "COD");
            json.put("status", order.status != null ? order.status : "PENDING");
            json.put("customerName", customerName != null ? customerName : "N/A");
            json.put("customerPhone", customerPhone != null ? customerPhone : "N/A");
            json.put("customerEmail", customerEmail);
            
            if (shippingAddress != null) {
                json.put("shippingAddress", shippingAddress.address != null ? shippingAddress.address : "");
                json.put("shippingWard", shippingAddress.ward != null ? shippingAddress.ward : "");
                json.put("shippingDistrict", shippingAddress.district != null ? shippingAddress.district : "");
                json.put("shippingCity", shippingAddress.city != null ? shippingAddress.city : "");
            } else {
                json.put("shippingAddress", "");
                json.put("shippingWard", "");
                json.put("shippingDistrict", "");
                json.put("shippingCity", "");
            }
            
            // Tạo danh sách sản phẩm với tên sản phẩm
            JSONArray itemsArray = new JSONArray();
            for (int i = 0; i < orderItems.size(); i++) {
                OrderItem item = orderItems.get(i);
                JSONObject itemJson = new JSONObject();
                
                // Tìm tên sản phẩm từ productInfos
                String productName = "Sản phẩm #" + item.productId;
                if (productInfos != null) {
                    for (ProductInfo productInfo : productInfos) {
                        if (productInfo.productId == item.productId || 
                            (item.productFirebaseDocumentId != null && 
                             item.productFirebaseDocumentId.equals(productInfo.productFirebaseDocId))) {
                            productName = productInfo.productName;
                            break;
                        }
                    }
                }
                
                itemJson.put("productName", productName);
                itemJson.put("quantity", item.quantity);
                itemJson.put("unitPrice", item.unitPrice);
                itemJson.put("totalPrice", item.totalPrice);
                if (item.size != null) itemJson.put("size", item.size);
                if (item.color != null) itemJson.put("color", item.color);
                itemsArray.put(itemJson);
            }
            json.put("orderItems", itemsArray);
            
            RequestBody body = RequestBody.create(json.toString(), JSON);
            Request request = new Request.Builder()
                .url(BASE_URL + "/order-confirmation-detailed")
                .post(body)
                .build();
            
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Lỗi gửi email xác nhận đơn hàng: " + e.getMessage());
                    if (callback != null) {
                        callback.onFailure(call, e);
                    }
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        Log.d(TAG, "Email xác nhận đơn hàng đã được gửi thành công");
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "";
                        Log.e(TAG, "Lỗi gửi email xác nhận đơn hàng. Status: " + response.code() + ", Body: " + errorBody);
                    }
                    if (callback != null) {
                        callback.onResponse(call, response);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Lỗi khi tạo request gửi email xác nhận đơn hàng: " + e.getMessage());
            if (callback != null) {
                callback.onFailure(null, new IOException(e));
            }
        }
    }

    /**
     * Gửi email đơn hàng đã giao thành công với đầy đủ thông tin
     */
    public void sendOrderDeliveredEmailDetailed(String email, String orderNumber, String deliveryDate,
                                                String status, String paymentStatus, double totalAmount,
                                                String paymentMethod, Address shippingAddress,
                                                List<OrderItem> orderItems, List<ProductInfo> productInfos,
                                                Callback callback) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("orderNumber", orderNumber);
            json.put("deliveryDate", deliveryDate != null ? deliveryDate : "");
            json.put("status", status != null ? status : "DELIVERED");
            json.put("paymentStatus", paymentStatus != null ? paymentStatus : "PAID");
            json.put("totalAmount", totalAmount);
            json.put("paymentMethod", paymentMethod != null ? paymentMethod : "COD");
            
            if (shippingAddress != null) {
                json.put("shippingAddress", shippingAddress.address != null ? shippingAddress.address : "");
                json.put("shippingWard", shippingAddress.ward != null ? shippingAddress.ward : "");
                json.put("shippingDistrict", shippingAddress.district != null ? shippingAddress.district : "");
                json.put("shippingCity", shippingAddress.city != null ? shippingAddress.city : "");
            } else {
                json.put("shippingAddress", "");
                json.put("shippingWard", "");
                json.put("shippingDistrict", "");
                json.put("shippingCity", "");
            }
            
            // Tạo danh sách sản phẩm với tên sản phẩm, size và màu
            JSONArray itemsArray = new JSONArray();
            if (orderItems != null) {
                for (OrderItem item : orderItems) {
                    JSONObject itemJson = new JSONObject();
                    
                    // Tìm tên sản phẩm từ productInfos
                    String productName = "Sản phẩm #" + item.productId;
                    if (productInfos != null) {
                        for (ProductInfo productInfo : productInfos) {
                            if (productInfo.productId == item.productId || 
                                (item.productFirebaseDocumentId != null && 
                                 item.productFirebaseDocumentId.equals(productInfo.productFirebaseDocId))) {
                                productName = productInfo.productName;
                                break;
                            }
                        }
                    }
                    
                    itemJson.put("productName", productName);
                    itemJson.put("quantity", item.quantity);
                    itemJson.put("unitPrice", item.unitPrice);
                    itemJson.put("totalPrice", item.totalPrice);
                    if (item.size != null) itemJson.put("size", item.size);
                    if (item.color != null) itemJson.put("color", item.color);
                    itemsArray.put(itemJson);
                }
            }
            json.put("orderItems", itemsArray);
            
            RequestBody body = RequestBody.create(json.toString(), JSON);
            Request request = new Request.Builder()
                .url(BASE_URL + "/order-delivered-detailed")
                .post(body)
                .build();
            
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Lỗi gửi email đơn hàng đã giao: " + e.getMessage());
                    if (callback != null) {
                        callback.onFailure(call, e);
                    }
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        Log.d(TAG, "Email đơn hàng đã giao đã được gửi thành công");
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "";
                        Log.e(TAG, "Lỗi gửi email đơn hàng đã giao. Status: " + response.code() + ", Body: " + errorBody);
                    }
                    if (callback != null) {
                        callback.onResponse(call, response);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Lỗi khi tạo request gửi email đơn hàng đã giao: " + e.getMessage());
            if (callback != null) {
                callback.onFailure(null, new IOException(e));
            }
        }
    }

    /**
     * Gửi email thanh toán thành công
     */
    public void sendPaymentSuccessEmail(String email, String orderNumber, String transactionId,
                                       String paymentMethod, double totalAmount,
                                       String recipientName, String recipientPhone,
                                       Address shippingAddress, 
                                       List<OrderItem> orderItems,
                                       List<ProductInfo> productInfos,
                                       Callback callback) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("orderNumber", orderNumber);
            json.put("transactionId", transactionId != null ? transactionId : "N/A");
            json.put("paymentMethod", paymentMethod != null ? paymentMethod : "VNPAY");
            json.put("status", "PAID");
            json.put("totalAmount", totalAmount);
            json.put("recipientName", recipientName != null ? recipientName : "N/A");
            json.put("recipientPhone", recipientPhone != null ? recipientPhone : "N/A");
            
            if (shippingAddress != null) {
                json.put("shippingAddress", shippingAddress.address != null ? shippingAddress.address : "");
                json.put("shippingWard", shippingAddress.ward != null ? shippingAddress.ward : "");
                json.put("shippingDistrict", shippingAddress.district != null ? shippingAddress.district : "");
                json.put("shippingCity", shippingAddress.city != null ? shippingAddress.city : "");
            } else {
                json.put("shippingAddress", "");
                json.put("shippingWard", "");
                json.put("shippingDistrict", "");
                json.put("shippingCity", "");
            }
            
            // Tạo danh sách sản phẩm với tên sản phẩm, size và màu
            JSONArray itemsArray = new JSONArray();
            if (orderItems != null) {
                for (OrderItem item : orderItems) {
                    JSONObject itemJson = new JSONObject();
                    
                    // Tìm tên sản phẩm từ productInfos
                    String productName = "Sản phẩm #" + item.productId;
                    if (productInfos != null) {
                        for (ProductInfo productInfo : productInfos) {
                            if (productInfo.productId == item.productId || 
                                (item.productFirebaseDocumentId != null && 
                                 item.productFirebaseDocumentId.equals(productInfo.productFirebaseDocId))) {
                                productName = productInfo.productName;
                                break;
                            }
                        }
                    }
                    
                    itemJson.put("productName", productName);
                    itemJson.put("quantity", item.quantity);
                    itemJson.put("unitPrice", item.unitPrice);
                    itemJson.put("totalPrice", item.totalPrice);
                    if (item.size != null) itemJson.put("size", item.size);
                    if (item.color != null) itemJson.put("color", item.color);
                    itemsArray.put(itemJson);
                }
            }
            json.put("orderItems", itemsArray);
            
            RequestBody body = RequestBody.create(json.toString(), JSON);
            Request request = new Request.Builder()
                .url(BASE_URL + "/payment-success")
                .post(body)
                .build();
            
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Lỗi gửi email thanh toán thành công: " + e.getMessage());
                    if (callback != null) {
                        callback.onFailure(call, e);
                    }
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        Log.d(TAG, "Email thanh toán thành công đã được gửi");
                    } else {
                        Log.e(TAG, "Lỗi gửi email thanh toán thành công. Status: " + response.code());
                    }
                    if (callback != null) {
                        callback.onResponse(call, response);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Lỗi khi tạo request gửi email thanh toán thành công: " + e.getMessage());
            if (callback != null) {
                callback.onFailure(null, new IOException(e));
            }
        }
    }

    /**
     * Format timestamp thành dd/MM/yyyy HH:mm
     */
    private String formatDate(long timestamp) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        } catch (Exception e) {
            Log.e(TAG, "Lỗi format date: " + e.getMessage());
            return "N/A";
        }
    }

    /**
     * Gửi email reset password
     */
    public void sendResetPasswordEmail(String email, String username, String resetUrl, Callback callback) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("username", username != null ? username : "");
            json.put("resetUrl", resetUrl);
            
            RequestBody body = RequestBody.create(json.toString(), JSON);
            Request request = new Request.Builder()
                .url(BASE_URL + "/reset-password")
                .post(body)
                .build();
            
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Lỗi gửi email reset password: " + e.getMessage());
                    if (callback != null) {
                        callback.onFailure(call, e);
                    }
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        Log.d(TAG, "Email reset password đã được gửi thành công");
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "";
                        Log.e(TAG, "Lỗi gửi email reset password. Status: " + response.code() + ", Body: " + errorBody);
                    }
                    if (callback != null) {
                        callback.onResponse(call, response);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Lỗi khi tạo request gửi email reset password: " + e.getMessage());
            if (callback != null) {
                callback.onFailure(null, new IOException(e));
            }
        }
    }

    /**
     * Class để lưu thông tin sản phẩm (tên sản phẩm)
     */
    public static class ProductInfo {
        public int productId;
        public String productFirebaseDocId;
        public String productName;

        public ProductInfo(int productId, String productFirebaseDocId, String productName) {
            this.productId = productId;
            this.productFirebaseDocId = productFirebaseDocId;
            this.productName = productName;
        }
    }
}

