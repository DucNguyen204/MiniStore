package com.example.vnpay_backend.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service để quản lý trạng thái đơn hàng thanh toán VNPay
 */
@Service
public class OrderService {

    public static class OrderInfo {
        public long amount;
        public String status;
        public String transactionNo;
    }

    private final Map<String, OrderInfo> orders = new ConcurrentHashMap<>();

    public void savePending(String txnRef, long amountVnd) {
        OrderInfo info = new OrderInfo();
        info.amount = amountVnd;
        info.status = "PENDING";
        orders.put(txnRef, info);
    }

    public boolean exists(String txnRef) {
        return orders.containsKey(txnRef);
    }

    public boolean amountMatches(String txnRef, long amountVnd) {
        OrderInfo info = orders.get(txnRef);
        return info != null && info.amount == amountVnd;
    }

    public boolean isFinished(String txnRef) {
        OrderInfo info = orders.get(txnRef);
        return info != null && !"PENDING".equals(info.status);
    }

    public void markSuccess(String txnRef, String transactionNo) {
        OrderInfo info = orders.get(txnRef);
        if (info != null) {
            info.status = "SUCCESS";
            info.transactionNo = transactionNo;
        }
    }

    public void markFailed(String txnRef) {
        OrderInfo info = orders.get(txnRef);
        if (info != null) {
            info.status = "FAILED";
        }
    }

    public String getStatus(String txnRef) {
        OrderInfo info = orders.get(txnRef);
        return info != null ? info.status : "NOT_FOUND";
    }
}

