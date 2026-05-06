package com.example.vnpay_backend.controller;

import com.example.vnpay_backend.dto.EmailRequest;
import com.example.vnpay_backend.dto.EmailResponse;
import com.example.vnpay_backend.dto.OrderConfirmationEmailRequest;
import com.example.vnpay_backend.dto.PaymentSuccessEmailRequest;
import com.example.vnpay_backend.dto.ResetPasswordEmailRequest;
import com.example.vnpay_backend.dto.RegistrationEmailRequest;
import com.example.vnpay_backend.dto.OrderDeliveredEmailRequest;
import com.example.vnpay_backend.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controller để xử lý các API gửi email
 */
@RestController
@RequestMapping("/api/email")
public class EmailController {

    @Autowired
    private EmailService emailService;

    /**
     * API gửi email tùy chỉnh
     */
    @PostMapping("/send")
    public ResponseEntity<EmailResponse> sendEmail(@RequestBody EmailRequest emailRequest) {
        if (emailRequest.getTo() == null || emailRequest.getTo().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Email người nhận không được để trống", 400));
        }

        if (emailRequest.getSubject() == null || emailRequest.getSubject().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Tiêu đề email không được để trống", 400));
        }

        if ((emailRequest.getTextContent() == null || emailRequest.getTextContent().isEmpty()) &&
            (emailRequest.getHtmlContent() == null || emailRequest.getHtmlContent().isEmpty())) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Nội dung email không được để trống", 400));
        }

        EmailResponse response = emailService.sendEmail(emailRequest);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * API gửi email đăng ký tài khoản 
     */
    @PostMapping("/registration")
    public ResponseEntity<EmailResponse> sendRegistrationEmail(
            @RequestParam String email,
            @RequestParam String username,
            @RequestParam(required = false) String fullName) {
        
        if (email == null || email.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Email không được để trống", 400));
        }

        if (username == null || username.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Username không được để trống", 400));
        }

        EmailResponse response = emailService.sendRegistrationEmail(email, username, fullName);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * API gửi email đăng ký tài khoản với đầy đủ thông tin
     */
    @PostMapping("/registration-detailed")
    public ResponseEntity<EmailResponse> sendRegistrationEmailDetailed(
            @RequestBody RegistrationEmailRequest request) {
        
        if (request.getEmail() == null || request.getEmail().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Email không được để trống", 400));
        }

        if (request.getUsername() == null || request.getUsername().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Username không được để trống", 400));
        }

        EmailResponse response = emailService.sendRegistrationEmailDetailed(request);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * API gửi email xác nhận đơn hàng
     */
    @PostMapping("/order-confirmation")
    public ResponseEntity<EmailResponse> sendOrderConfirmationEmail(
            @RequestParam String email,
            @RequestParam String orderNumber,
            @RequestParam double totalAmount) {
        
        if (email == null || email.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Email không được để trống", 400));
        }

        if (orderNumber == null || orderNumber.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Mã đơn hàng không được để trống", 400));
        }

        EmailResponse response = emailService.sendOrderConfirmationEmail(email, orderNumber, totalAmount);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * API gửi email xác nhận đơn hàng chi tiết
     */
    @PostMapping("/order-confirmation-detailed")
    public ResponseEntity<EmailResponse> sendOrderConfirmationEmailDetailed(
            @RequestBody OrderConfirmationEmailRequest request) {
        
        if (request.getEmail() == null || request.getEmail().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Email không được để trống", 400));
        }

        if (request.getOrderNumber() == null || request.getOrderNumber().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Mã đơn hàng không được để trống", 400));
        }

        EmailResponse response = emailService.sendOrderConfirmationEmailDetailed(request);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }



    /**
     * API gửi email đơn hàng đã giao thành công
     */
    @PostMapping("/order-delivered")
    public ResponseEntity<EmailResponse> sendOrderDeliveredEmail(
            @RequestParam String email,
            @RequestParam String orderNumber,
            @RequestParam(required = false) String deliveryDate) {
        
        if (email == null || email.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Email không được để trống", 400));
        }

        if (orderNumber == null || orderNumber.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Mã đơn hàng không được để trống", 400));
        }

        EmailResponse response = emailService.sendOrderDeliveredEmail(email, orderNumber, deliveryDate);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * API gửi email đơn hàng đã giao thành công với đầy đủ thông tin
     */
    @PostMapping("/order-delivered-detailed")
    public ResponseEntity<EmailResponse> sendOrderDeliveredEmailDetailed(
            @RequestBody OrderDeliveredEmailRequest request) {
        
        if (request.getEmail() == null || request.getEmail().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Email không được để trống", 400));
        }

        if (request.getOrderNumber() == null || request.getOrderNumber().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Mã đơn hàng không được để trống", 400));
        }

        EmailResponse response = emailService.sendOrderDeliveredEmailDetailed(request);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * API gửi email thanh toán thành công
     */
    @PostMapping("/payment-success")
    public ResponseEntity<EmailResponse> sendPaymentSuccessEmail(
            @RequestBody PaymentSuccessEmailRequest request) {
        
        if (request.getEmail() == null || request.getEmail().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Email không được để trống", 400));
        }

        if (request.getOrderNumber() == null || request.getOrderNumber().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Mã đơn hàng không được để trống", 400));
        }

        EmailResponse response = emailService.sendPaymentSuccessEmail(request);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * API gửi email đặt lại mật khẩu
     */
    @PostMapping("/reset-password")
    public ResponseEntity<EmailResponse> sendResetPasswordEmail(
            @RequestBody ResetPasswordEmailRequest request) {
        
        if (request.getEmail() == null || request.getEmail().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Email không được để trống", 400));
        }

        if (request.getResetUrl() == null || request.getResetUrl().isEmpty()) {
            return ResponseEntity.badRequest()
                .body(new EmailResponse(false, "Reset URL không được để trống", 400));
        }

        EmailResponse response = emailService.sendResetPasswordEmail(request);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

}

