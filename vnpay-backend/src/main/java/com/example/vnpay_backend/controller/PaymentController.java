package com.example.vnpay_backend.controller;

import com.example.vnpay_backend.config.VnpayConfig;
import com.example.vnpay_backend.dto.CreatePaymentRequest;
import com.example.vnpay_backend.dto.CreatePaymentResponse;
import com.example.vnpay_backend.dto.OrderStatusResponse;
import com.example.vnpay_backend.service.OrderService;
import com.example.vnpay_backend.util.VnpayUtil;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Controller để xử lý các API thanh toán VNPay
 */
@RestController
@RequestMapping("/api/payments/vnpay")
public class PaymentController {

    private final VnpayConfig cfg;
    private final OrderService orderService;

    public PaymentController(VnpayConfig cfg, OrderService orderService) {
        this.cfg = cfg;
        this.orderService = orderService;
    }

    /**
     * API tạo payment URL từ VNPay
     */
    @PostMapping("/create")
    public CreatePaymentResponse create(@RequestBody CreatePaymentRequest req, HttpServletRequest httpReq) throws Exception {
        String ipAddr = clientIp(httpReq);
        String txnRef = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        long amount = req.getAmount() * 100;

        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMddHHmmss");
        String createDate = fmt.format(cal.getTime());
        cal.add(Calendar.MINUTE, 15);
        String expireDate = fmt.format(cal.getTime());

        Map<String, String> params = new HashMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", cfg.getTmnCode());
        params.put("vnp_Amount", String.valueOf(amount));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", txnRef);
        params.put("vnp_OrderInfo", req.getOrderInfo());
        params.put("vnp_OrderType", req.getOrderType());
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", cfg.getReturnUrl());
        params.put("vnp_IpAddr", ipAddr);
        params.put("vnp_CreateDate", createDate);
        params.put("vnp_ExpireDate", expireDate);
        if (req.getBankCode() != null && !req.getBankCode().isEmpty()) {
            params.put("vnp_BankCode", req.getBankCode());
        }

        String hashData = VnpayUtil.buildQuery(params);
        String secureHash = VnpayUtil.hmacSHA512(cfg.getHashSecret(), hashData);
        params.put("vnp_SecureHash", secureHash);

        String paymentUrl = cfg.getPayUrl() + "?" + VnpayUtil.buildQuery(params);
        orderService.savePending(txnRef, req.getAmount());
        return new CreatePaymentResponse(paymentUrl, txnRef);
    }

    /**
     * API xử lý IPN (Instant Payment Notification) callback từ VNPay
     */
    @GetMapping("/ipn")
    public Map<String, String> ipn(HttpServletRequest request) throws Exception {
        Map<String, String> fields = extract(request);
        String secureHash = fields.remove("vnp_SecureHash");
        fields.remove("vnp_SecureHashType");

        String calc = VnpayUtil.hmacSHA512(cfg.getHashSecret(), VnpayUtil.buildQuery(fields));
        if (!calc.equals(secureHash)) return rsp("97", "Checksum không hợp lệ");

        String txnRef = fields.get("vnp_TxnRef");
        long amount = Long.parseLong(fields.get("vnp_Amount")) / 100;
        if (!orderService.exists(txnRef)) return rsp("01", "Không tìm thấy đơn hàng");
        if (!orderService.amountMatches(txnRef, amount)) return rsp("04", "Số tiền không khớp");
        if (orderService.isFinished(txnRef)) return rsp("02", "Đơn hàng đã được xác nhận");

        boolean success = "00".equals(fields.get("vnp_ResponseCode")) && "00".equals(fields.get("vnp_TransactionStatus"));
        if (success) orderService.markSuccess(txnRef, fields.get("vnp_TransactionNo"));
        else orderService.markFailed(txnRef);
        return rsp("00", "Xác nhận thành công");
    }

    /**
     * API kiểm tra trạng thái đơn hàng
     */
    @GetMapping("/status")
    public OrderStatusResponse status(@RequestParam String txnRef) {
        return new OrderStatusResponse(orderService.getStatus(txnRef));
    }

    private Map<String, String> rsp(String code, String msg) {
        return Map.of("RspCode", code, "Message", msg);
    }

    private Map<String, String> extract(HttpServletRequest req) {
        Map<String, String> map = new HashMap<>();
        req.getParameterMap().forEach((k, v) -> map.put(k, v[0]));
        return map;
    }

    private String clientIp(HttpServletRequest req) {
        String ip = req.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty()) return ip.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}

