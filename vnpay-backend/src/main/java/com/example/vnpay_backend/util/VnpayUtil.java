package com.example.vnpay_backend.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Utility class cho các hàm hỗ trợ xử lý VNPay
 */
public class VnpayUtil {

    /**
     * Mã hóa dữ liệu bằng thuật toán HMAC-SHA512
     */
    public static String hmacSHA512(String key, String data) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA512");
            hmac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] bytes = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Cannot sign data", e);
        }
    }

    /**
     * Xây dựng query string từ Map parameters
     */
    public static String buildQuery(Map<String, String> params) throws UnsupportedEncodingException {
        List<String> keys = new ArrayList<>(params.keySet());
        Collections.sort(keys);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < keys.size(); i++) {
            String k = keys.get(i);
            String v = params.get(k);
            if (v != null && !v.isEmpty()) {
                sb.append(URLEncoder.encode(k, StandardCharsets.US_ASCII.toString()))
                  .append("=")
                  .append(URLEncoder.encode(v, StandardCharsets.US_ASCII.toString()));
                if (i < keys.size() - 1) sb.append("&");
            }
        }
        return sb.toString();
    }
}

