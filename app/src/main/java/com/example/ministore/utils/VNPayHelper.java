package com.example.ministore.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import com.example.ministore.ui.customer.VNPayActivity;

public class VNPayHelper {
    
    private static final String TAG = "VNPayHelper";
    
    public static final String VNPAY_SANDBOX_URL = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    public static final String VNPAY_PRODUCTION_URL = "https://www.vnpayment.vn/paymentv2/vpcpay.html";
    public static final String VNPAY_DEEP_LINK_SCHEME = "vnpay://";
    public static final String RETURN_URL_SCHEME = "ministore://payment/vnpay";
    
    public interface PaymentCallback {
        void onSuccess(String orderId, String transactionId, String amount);
        void onFailure(String errorCode, String errorMessage);
        void onCancel();
    }
    
    public static void openPayment(Context context, String paymentUrl, 
                                   String orderId, String orderNumber, int requestCode) {
        if (paymentUrl == null || paymentUrl.isEmpty()) {
            Log.e(TAG, "Payment URL is null or empty");
            return;
        }
        Intent intent = new Intent(context, VNPayActivity.class);
        intent.putExtra("payment_url", paymentUrl);
        intent.putExtra("order_id", orderId);
        intent.putExtra("order_number", orderNumber);
        
        if (context instanceof android.app.Activity) {
            ((android.app.Activity) context).startActivityForResult(intent, requestCode);
        } else {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        }
    }
    
    public static boolean canOpenVNPayApp(Context context) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(VNPAY_DEEP_LINK_SCHEME));
        return intent.resolveActivity(context.getPackageManager()) != null;
    }
    
    public static PaymentResult parsePaymentResult(String callbackUrl) {
        if (callbackUrl == null || callbackUrl.isEmpty()) {
            return null;
        }
        
        PaymentResult result = new PaymentResult();
        try {
            Uri uri = Uri.parse(callbackUrl);
            result.responseCode = uri.getQueryParameter("vnp_ResponseCode");
            result.transactionId = uri.getQueryParameter("vnp_TransactionNo");
            result.orderId = uri.getQueryParameter("vnp_TxnRef");
            result.amount = uri.getQueryParameter("vnp_Amount");
            result.bankCode = uri.getQueryParameter("vnp_BankCode");
            result.payDate = uri.getQueryParameter("vnp_PayDate");
            result.secureHash = uri.getQueryParameter("vnp_SecureHash");
            result.message = uri.getQueryParameter("vnp_ResponseMessage");
            result.isSuccess = "00".equals(result.responseCode);
            
        } catch (Exception e) {
            Log.e(TAG, "Error parsing payment result", e);
            return null;
        }
        
        return result;
    }
    
    public static class PaymentResult {
        public String responseCode;
        public String transactionId;
        public String orderId;
        public String amount;
        public String bankCode;
        public String payDate;
        public String secureHash;
        public String message;
        public boolean isSuccess;
        
        public long getAmountInVND() {
            try {
                if (amount != null && !amount.isEmpty()) {
                    return Long.parseLong(amount) / 100;
                }
            } catch (NumberFormatException e) {
                Log.e(TAG, "Error parsing amount", e);
            }
            return 0;
        }
        
        public String getUserMessage() {
            if (isSuccess) {
                return "Thanh toán thành công!";
            } else {
                return message != null ? message : "Thanh toán thất bại";
            }
        }
    }
    
    public static String createReturnUrl(String orderId) {
        return RETURN_URL_SCHEME + "?order_id=" + orderId;
    }
}




