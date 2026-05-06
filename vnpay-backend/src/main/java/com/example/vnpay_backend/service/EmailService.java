package com.example.vnpay_backend.service;

import com.example.vnpay_backend.config.SendGridConfig;
import com.example.vnpay_backend.dto.EmailRequest;
import com.example.vnpay_backend.dto.EmailResponse;
import com.example.vnpay_backend.dto.OrderConfirmationEmailRequest;
import com.example.vnpay_backend.dto.PaymentSuccessEmailRequest;
import com.example.vnpay_backend.dto.ResetPasswordEmailRequest;
import com.example.vnpay_backend.dto.RegistrationEmailRequest;
import com.example.vnpay_backend.dto.OrderDeliveredEmailRequest;
import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * Service để gửi email sử dụng SendGrid
 */
@Service
public class EmailService {
    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    @Autowired
    private SendGridConfig sendGridConfig;

    /**
     * Gửi email với cả text và HTML
     */
    public EmailResponse sendEmail(String to, String subject, String textContent, String htmlContent) {
        try {
            if (sendGridConfig.getApiKey() == null || sendGridConfig.getApiKey().isEmpty()) {
                logger.error("SendGrid API key chưa được cấu hình");
                return new EmailResponse(false, "SendGrid API key chưa được cấu hình", 500);
            }

            if (sendGridConfig.getFromEmail() == null || sendGridConfig.getFromEmail().isEmpty()) {
                logger.error("Email người gửi chưa được cấu hình");
                return new EmailResponse(false, "Email người gửi chưa được cấu hình", 500);
            }

            Email from = new Email(sendGridConfig.getFromEmail(), 
                                   sendGridConfig.getFromName() != null ? sendGridConfig.getFromName() : "MiniStore");
            Email toEmail = new Email(to);
            
            if ((textContent == null || textContent.isEmpty()) && 
                (htmlContent == null || htmlContent.isEmpty())) {
                logger.error("Nội dung email không được để trống");
                return new EmailResponse(false, "Nội dung email không được để trống", 400);
            }

            Mail mail;
            if (textContent != null && !textContent.isEmpty()) {
                Content textContentObj = new Content("text/plain", textContent);
                mail = new Mail(from, subject, toEmail, textContentObj);
                
                if (htmlContent != null && !htmlContent.isEmpty()) {
                    Content htmlContentObj = new Content("text/html", htmlContent);
                    mail.addContent(htmlContentObj);
                }
            } else {
                Content htmlContentObj = new Content("text/html", htmlContent);
                mail = new Mail(from, subject, toEmail, htmlContentObj);
            }

            SendGrid sg = new SendGrid(sendGridConfig.getApiKey());
            Request request = new Request();
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());

            Response response = sg.api(request);
            int statusCode = response.getStatusCode();
            if (statusCode >= 200 && statusCode < 300) {
                logger.info("Email đã được gửi thành công đến: {}", to);
                return new EmailResponse(true, "Email đã được gửi thành công", statusCode);
            } else {
                logger.error("Lỗi khi gửi email. Status code: {}, Body: {}", 
                            statusCode, response.getBody());
                return new EmailResponse(false, 
                    "Lỗi khi gửi email: " + response.getBody(), statusCode);
            }

        } catch (IOException e) {
            logger.error("Lỗi IOException khi gửi email: {}", e.getMessage(), e);
            return new EmailResponse(false, "Lỗi khi gửi email: " + e.getMessage(), 500);
        } catch (Exception e) {
            logger.error("Lỗi không xác định khi gửi email: {}", e.getMessage(), e);
            return new EmailResponse(false, "Lỗi không xác định: " + e.getMessage(), 500);
        }
    }

    /**
     * Gửi email từ EmailRequest DTO
     */
    public EmailResponse sendEmail(EmailRequest emailRequest) {
        return sendEmail(
            emailRequest.getTo(),
            emailRequest.getSubject(),
            emailRequest.getTextContent(),
            emailRequest.getHtmlContent()
        );
    }

    /**
     * Gửi email đăng ký tài khoản (method cũ - giữ lại để tương thích)
     */
    public EmailResponse sendRegistrationEmail(String to, String username, String fullName) {
        RegistrationEmailRequest request = new RegistrationEmailRequest();
        request.setEmail(to);
        request.setUsername(username);
        request.setFullName(fullName);
        return sendRegistrationEmailDetailed(request);
    }

    /**
     * Gửi email đăng ký tài khoản với đầy đủ thông tin
     */
    public EmailResponse sendRegistrationEmailDetailed(RegistrationEmailRequest request) {
        String subject = "Chào mừng đến với MiniStore!";
        StringBuilder fullAddress = new StringBuilder();
        if (request.getAddress() != null && !request.getAddress().isEmpty()) {
            fullAddress.append(request.getAddress());
        }
        if (request.getWard() != null && !request.getWard().isEmpty()) {
            if (fullAddress.length() > 0) fullAddress.append(", ");
            fullAddress.append(request.getWard());
        }
        if (request.getDistrict() != null && !request.getDistrict().isEmpty()) {
            if (fullAddress.length() > 0) fullAddress.append(", ");
            fullAddress.append(request.getDistrict());
        }
        if (request.getCity() != null && !request.getCity().isEmpty()) {
            if (fullAddress.length() > 0) fullAddress.append(", ");
            fullAddress.append(request.getCity());
        }
        
        String displayName = request.getFullName() != null && !request.getFullName().isEmpty() 
            ? request.getFullName() 
            : request.getUsername();
        
        String htmlContent = String.format(
            "<html>" +
            "<body style='font-family: Arial, sans-serif; padding: 20px; background-color: #f5f5f5;'>" +
            "<div style='max-width: 600px; margin: 0 auto; background-color: white; padding: 30px; border-radius: 10px;'>" +
            "<h2 style='color: #4CAF50; margin-top: 0;'>Chào mừng đến với MiniStore!</h2>" +
            "<p>Xin chào <strong>%s</strong>,</p>" +
            "<p>Cảm ơn bạn đã đăng ký tài khoản tại MiniStore.</p>" +
            "<div style='background-color: #e8f5e9; padding: 15px; border-radius: 5px; margin: 20px 0; border-left: 4px solid #4CAF50;'>" +
            "<h3 style='color: #333; margin-top: 0; border-bottom: 2px solid #4CAF50; padding-bottom: 10px;'>Thông tin tài khoản của bạn</h3>" +
            "<p style='margin: 8px 0;'><strong>Tên đăng nhập:</strong> <span style='color: #2196F3;'>%s</span></p>" +
            "<p style='margin: 8px 0;'><strong>Email:</strong> <span style='color: #2196F3;'>%s</span></p>" +
            "<p style='margin: 8px 0;'><strong>Họ tên:</strong> <span style='color: #2196F3;'>%s</span></p>" +
            "<p style='margin: 8px 0;'><strong>Số điện thoại:</strong> <span style='color: #2196F3;'>%s</span></p>" +
            "<p style='margin: 8px 0;'><strong>Địa chỉ:</strong> <span style='color: #2196F3;'>%s</span></p>" +
            "</div>" +
            "<p style='margin-top: 30px; color: #666;'>Chúc bạn mua sắm vui vẻ tại MiniStore!</p>" +
            "<p style='margin-top: 20px;'>Trân trọng,<br><strong>Đội ngũ MiniStore</strong></p>" +
            "</div>" +
            "</body>" +
            "</html>",
            displayName,
            request.getUsername() != null ? request.getUsername() : "N/A",
            request.getEmail() != null ? request.getEmail() : "N/A",
            request.getFullName() != null && !request.getFullName().isEmpty() ? request.getFullName() : "Chưa cập nhật",
            request.getPhone() != null && !request.getPhone().isEmpty() ? request.getPhone() : "Chưa cập nhật",
            fullAddress.length() > 0 ? fullAddress.toString() : "Chưa cập nhật"
        );
        
        String textContent = String.format(
            "Chào mừng đến với MiniStore!\n\n" +
            "Xin chào %s,\n\n" +
            "Cảm ơn bạn đã đăng ký tài khoản tại MiniStore.\n\n" +
            "Thông tin tài khoản của bạn:\n" +
            "- Tên đăng nhập: %s\n" +
            "- Email: %s\n" +
            "- Họ tên: %s\n" +
            "- Số điện thoại: %s\n" +
            "- Địa chỉ: %s\n\n" +
            "Chúc bạn mua sắm vui vẻ tại MiniStore!\n\n" +
            "Trân trọng,\nĐội ngũ MiniStore",
            displayName,
            request.getUsername() != null ? request.getUsername() : "N/A",
            request.getEmail() != null ? request.getEmail() : "N/A",
            request.getFullName() != null && !request.getFullName().isEmpty() ? request.getFullName() : "Chưa cập nhật",
            request.getPhone() != null && !request.getPhone().isEmpty() ? request.getPhone() : "Chưa cập nhật",
            fullAddress.length() > 0 ? fullAddress.toString() : "Chưa cập nhật"
        );

        return sendEmail(request.getEmail(), subject, textContent, htmlContent);
    }

    /**
     * Gửi email thông báo đơn hàng
     */
    public EmailResponse sendOrderConfirmationEmail(String to, String orderNumber, double totalAmount) {
        String subject = "Xác nhận đơn hàng #" + orderNumber;
        String htmlContent = String.format(
            "<html>" +
            "<body style='font-family: Arial, sans-serif;'>" +
            "<h2 style='color: #2196F3;'>Xác nhận đơn hàng</h2>" +
            "<p>Cảm ơn bạn đã đặt hàng tại MiniStore!</p>" +
            "<p>Mã đơn hàng: <strong>#%s</strong></p>" +
            "<p>Tổng tiền: <strong>%,.0f VNĐ</strong></p>" +
            "<p>Chúng tôi sẽ xử lý đơn hàng của bạn trong thời gian sớm nhất.</p>" +
            "<p>Trân trọng,<br>Đội ngũ MiniStore</p>" +
            "</body>" +
            "</html>",
            orderNumber,
            totalAmount
        );
        
        String textContent = String.format(
            "Xác nhận đơn hàng\n\n" +
            "Cảm ơn bạn đã đặt hàng tại MiniStore!\n\n" +
            "Mã đơn hàng: #%s\n" +
            "Tổng tiền: %,.0f VNĐ\n\n" +
            "Chúng tôi sẽ xử lý đơn hàng của bạn trong thời gian sớm nhất.\n\n" +
            "Trân trọng,\nĐội ngũ MiniStore",
            orderNumber,
            totalAmount
        );

        return sendEmail(to, subject, textContent, htmlContent);
    }

    /**
     * Gửi email xác nhận đơn hàng chi tiết
     */
    public EmailResponse sendOrderConfirmationEmailDetailed(OrderConfirmationEmailRequest request) {
        String subject = "Xác nhận đơn hàng #" + request.getOrderNumber();
        
        StringBuilder shippingAddressFull = new StringBuilder();
        if (request.getShippingAddress() != null && !request.getShippingAddress().isEmpty()) {
            shippingAddressFull.append(request.getShippingAddress());
        }
        if (request.getShippingWard() != null && !request.getShippingWard().isEmpty()) {
            if (shippingAddressFull.length() > 0) shippingAddressFull.append(", ");
            shippingAddressFull.append(request.getShippingWard());
        }
        if (request.getShippingDistrict() != null && !request.getShippingDistrict().isEmpty()) {
            if (shippingAddressFull.length() > 0) shippingAddressFull.append(", ");
            shippingAddressFull.append(request.getShippingDistrict());
        }
        if (request.getShippingCity() != null && !request.getShippingCity().isEmpty()) {
            if (shippingAddressFull.length() > 0) shippingAddressFull.append(", ");
            shippingAddressFull.append(request.getShippingCity());
        }
        
        StringBuilder itemsHtml = new StringBuilder();
        if (request.getOrderItems() != null && !request.getOrderItems().isEmpty()) {
            itemsHtml.append("<table style='width: 100%%; border-collapse: collapse; margin: 20px 0;'>");
            itemsHtml.append("<thead><tr style='background-color: #f5f5f5;'>");
            itemsHtml.append("<th style='padding: 10px; text-align: left; border: 1px solid #ddd;'>Sản phẩm</th>");
            itemsHtml.append("<th style='padding: 10px; text-align: center; border: 1px solid #ddd;'>SL</th>");
            itemsHtml.append("<th style='padding: 10px; text-align: right; border: 1px solid #ddd;'>Đơn giá</th>");
            itemsHtml.append("<th style='padding: 10px; text-align: right; border: 1px solid #ddd;'>Thành tiền</th>");
            itemsHtml.append("</tr></thead><tbody>");
            
            for (OrderConfirmationEmailRequest.OrderItemInfo item : request.getOrderItems()) {
                itemsHtml.append("<tr>");
                String productInfo = item.getProductName();
                if (item.getSize() != null && !item.getSize().isEmpty()) {
                    productInfo += " - Size: " + item.getSize();
                }
                if (item.getColor() != null && !item.getColor().isEmpty()) {
                    productInfo += " - Màu: " + item.getColor();
                }
                itemsHtml.append(String.format(
                    "<td style='padding: 10px; border: 1px solid #ddd;'>%s</td>" +
                    "<td style='padding: 10px; text-align: center; border: 1px solid #ddd;'>%d</td>" +
                    "<td style='padding: 10px; text-align: right; border: 1px solid #ddd;'>%,.0f VNĐ</td>" +
                    "<td style='padding: 10px; text-align: right; border: 1px solid #ddd;'>%,.0f VNĐ</td>",
                    productInfo, item.getQuantity(), item.getUnitPrice(), item.getTotalPrice()
                ));
                itemsHtml.append("</tr>");
            }
            itemsHtml.append("</tbody></table>");
        }
        
        StringBuilder itemsText = new StringBuilder();
        if (request.getOrderItems() != null && !request.getOrderItems().isEmpty()) {
            for (OrderConfirmationEmailRequest.OrderItemInfo item : request.getOrderItems()) {
                String productInfo = item.getProductName();
                if (item.getSize() != null && !item.getSize().isEmpty()) {
                    productInfo += " - Size: " + item.getSize();
                }
                if (item.getColor() != null && !item.getColor().isEmpty()) {
                    productInfo += " - Màu: " + item.getColor();
                }
                itemsText.append(String.format(
                    "- %s (SL: %d) - %,.0f VNĐ x %d = %,.0f VNĐ\n",
                    productInfo, item.getQuantity(), item.getUnitPrice(), 
                    item.getQuantity(), item.getTotalPrice()
                ));
            }
        }
        
        String statusText = getStatusText(request.getStatus());
        String statusColor = getStatusColor(request.getStatus());
        String paymentMethodText = getPaymentMethodText(request.getPaymentMethod());
        
        String htmlContent = String.format(
            "<html>" +
            "<body style='font-family: Arial, sans-serif; padding: 20px; background-color: #f5f5f5;'>" +
            "<div style='max-width: 600px; margin: 0 auto; background-color: white; padding: 30px; border-radius: 10px;'>" +
            "<h2 style='color: #2196F3; margin-top: 0;'>Xác nhận đơn hàng</h2>" +
            "<p>Cảm ơn bạn đã đặt hàng tại MiniStore!</p>" +
            "<div style='background-color: #f9f9f9; padding: 15px; border-radius: 5px; margin: 20px 0;'>" +
            "<p style='margin: 5px 0;'><strong>Mã đơn hàng:</strong> #%s</p>" +
            "<p style='margin: 5px 0;'><strong>Ngày đặt:</strong> %s</p>" +
            "<p style='margin: 5px 0;'><strong>Trạng thái:</strong> <span style='color: %s;'>%s</span></p>" +
            "<p style='margin: 5px 0;'><strong>Phương thức thanh toán:</strong> %s</p>" +
            "<p style='margin: 5px 0;'><strong>Tổng tiền:</strong> <span style='color: #e91e63; font-size: 18px; font-weight: bold;'>%,.0f VNĐ</span></p>" +
            "</div>" +
            "<h3 style='color: #333; border-bottom: 2px solid #2196F3; padding-bottom: 10px;'>Thông tin khách hàng</h3>" +
            "<p><strong>Họ tên:</strong> %s</p>" +
            "<p><strong>Email:</strong> %s</p>" +
            "<p><strong>Số điện thoại:</strong> %s</p>" +
            "<h3 style='color: #333; border-bottom: 2px solid #2196F3; padding-bottom: 10px;'>Địa chỉ giao hàng</h3>" +
            "<p>%s</p>" +
            "<h3 style='color: #333; border-bottom: 2px solid #2196F3; padding-bottom: 10px;'>Chi tiết đơn hàng</h3>" +
            "%s" +
            "<div style='text-align: right; margin-top: 20px; padding-top: 20px; border-top: 2px solid #eee;'>" +
            "<p style='font-size: 20px;'><strong>Tổng cộng: <span style='color: #e91e63;'>%,.0f VNĐ</span></strong></p>" +
            "</div>" +
            "<p style='margin-top: 30px; color: #666;'>Chúng tôi sẽ xử lý đơn hàng của bạn trong thời gian sớm nhất.</p>" +
            "<p style='margin-top: 20px;'>Trân trọng,<br><strong>Đội ngũ MiniStore</strong></p>" +
            "</div>" +
            "</body>" +
            "</html>",
            request.getOrderNumber(),
            request.getOrderDate() != null ? request.getOrderDate() : "N/A",
            statusColor, statusText,
            paymentMethodText,
            request.getTotalAmount(),
            request.getCustomerName() != null ? request.getCustomerName() : "N/A",
            request.getCustomerEmail() != null ? request.getCustomerEmail() : "N/A",
            request.getCustomerPhone() != null ? request.getCustomerPhone() : "N/A",
            shippingAddressFull.toString(),
            itemsHtml.toString(),
            request.getTotalAmount()
        );
        
        String textContent = String.format(
            "Xác nhận đơn hàng\n\n" +
            "Cảm ơn bạn đã đặt hàng tại MiniStore!\n\n" +
            "Mã đơn hàng: #%s\n" +
            "Ngày đặt: %s\n" +
            "Trạng thái: %s\n" +
            "Phương thức thanh toán: %s\n" +
            "Tổng tiền: %,.0f VNĐ\n\n" +
            "Thông tin khách hàng:\n" +
            "- Họ tên: %s\n" +
            "- Email: %s\n" +
            "- Số điện thoại: %s\n\n" +
            "Địa chỉ giao hàng:\n%s\n\n" +
            "Chi tiết đơn hàng:\n%s\n" +
            "Tổng cộng: %,.0f VNĐ\n\n" +
            "Chúng tôi sẽ xử lý đơn hàng của bạn trong thời gian sớm nhất.\n\n" +
            "Trân trọng,\nĐội ngũ MiniStore",
            request.getOrderNumber(),
            request.getOrderDate() != null ? request.getOrderDate() : "N/A",
            statusText,
            paymentMethodText,
            request.getTotalAmount(),
            request.getCustomerName() != null ? request.getCustomerName() : "N/A",
            request.getCustomerEmail() != null ? request.getCustomerEmail() : "N/A",
            request.getCustomerPhone() != null ? request.getCustomerPhone() : "N/A",
            shippingAddressFull.toString(),
            itemsText.toString(),
            request.getTotalAmount()
        );

        return sendEmail(request.getEmail(), subject, textContent, htmlContent);
    }

    /**
     * Gửi email đơn hàng đã giao thành công (method cũ - giữ lại để tương thích)
     */
    public EmailResponse sendOrderDeliveredEmail(String to, String orderNumber, String deliveryDate) {
        OrderDeliveredEmailRequest request = new OrderDeliveredEmailRequest();
        request.setEmail(to);
        request.setOrderNumber(orderNumber);
        request.setDeliveryDate(deliveryDate);
        request.setStatus("DELIVERED");
        return sendOrderDeliveredEmailDetailed(request);
    }

    /**
     * Gửi email đơn hàng đã giao thành công với đầy đủ thông tin
     */
    public EmailResponse sendOrderDeliveredEmailDetailed(OrderDeliveredEmailRequest request) {
        String subject = "Đơn hàng #" + request.getOrderNumber() + " đã được giao thành công";
        StringBuilder shippingAddressFull = new StringBuilder();
        if (request.getShippingAddress() != null && !request.getShippingAddress().isEmpty()) {
            shippingAddressFull.append(request.getShippingAddress());
        }
        if (request.getShippingWard() != null && !request.getShippingWard().isEmpty()) {
            if (shippingAddressFull.length() > 0) shippingAddressFull.append(", ");
            shippingAddressFull.append(request.getShippingWard());
        }
        if (request.getShippingDistrict() != null && !request.getShippingDistrict().isEmpty()) {
            if (shippingAddressFull.length() > 0) shippingAddressFull.append(", ");
            shippingAddressFull.append(request.getShippingDistrict());
        }
        if (request.getShippingCity() != null && !request.getShippingCity().isEmpty()) {
            if (shippingAddressFull.length() > 0) shippingAddressFull.append(", ");
            shippingAddressFull.append(request.getShippingCity());
        }
        
        StringBuilder itemsHtml = new StringBuilder();
        if (request.getOrderItems() != null && !request.getOrderItems().isEmpty()) {
            itemsHtml.append("<table style='width: 100%%; border-collapse: collapse; margin: 20px 0;'>");
            itemsHtml.append("<thead><tr style='background-color: #f5f5f5;'>");
            itemsHtml.append("<th style='padding: 10px; text-align: left; border: 1px solid #ddd;'>Sản phẩm</th>");
            itemsHtml.append("<th style='padding: 10px; text-align: center; border: 1px solid #ddd;'>SL</th>");
            itemsHtml.append("<th style='padding: 10px; text-align: right; border: 1px solid #ddd;'>Đơn giá</th>");
            itemsHtml.append("<th style='padding: 10px; text-align: right; border: 1px solid #ddd;'>Thành tiền</th>");
            itemsHtml.append("</tr></thead><tbody>");
            
            for (OrderDeliveredEmailRequest.OrderItemInfo item : request.getOrderItems()) {
                itemsHtml.append("<tr>");
                String productInfo = item.getProductName();
                if (item.getSize() != null && !item.getSize().isEmpty()) {
                    productInfo += " - Size: " + item.getSize();
                }
                if (item.getColor() != null && !item.getColor().isEmpty()) {
                    productInfo += " - Màu: " + item.getColor();
                }
                itemsHtml.append(String.format(
                    "<td style='padding: 10px; border: 1px solid #ddd;'>%s</td>" +
                    "<td style='padding: 10px; text-align: center; border: 1px solid #ddd;'>%d</td>" +
                    "<td style='padding: 10px; text-align: right; border: 1px solid #ddd;'>%,.0f VNĐ</td>" +
                    "<td style='padding: 10px; text-align: right; border: 1px solid #ddd;'>%,.0f VNĐ</td>",
                    productInfo, item.getQuantity(), item.getUnitPrice(), item.getTotalPrice()
                ));
                itemsHtml.append("</tr>");
            }
            itemsHtml.append("</tbody></table>");
        }
        
        StringBuilder itemsText = new StringBuilder();
        if (request.getOrderItems() != null && !request.getOrderItems().isEmpty()) {
            for (OrderDeliveredEmailRequest.OrderItemInfo item : request.getOrderItems()) {
                String productInfo = item.getProductName();
                if (item.getSize() != null && !item.getSize().isEmpty()) {
                    productInfo += " - Size: " + item.getSize();
                }
                if (item.getColor() != null && !item.getColor().isEmpty()) {
                    productInfo += " - Màu: " + item.getColor();
                }
                itemsText.append(String.format(
                    "- %s (SL: %d) - %,.0f VNĐ x %d = %,.0f VNĐ\n",
                    productInfo, item.getQuantity(), item.getUnitPrice(), 
                    item.getQuantity(), item.getTotalPrice()
                ));
            }
        }
        
        String statusText = getStatusText(request.getStatus());
        String statusColor = getStatusColor(request.getStatus());
        String paymentStatusText = getPaymentStatusText(request.getPaymentStatus());
        String paymentStatusColor = getPaymentStatusColor(request.getPaymentStatus());
        String paymentMethodText = getPaymentMethodText(request.getPaymentMethod());
        
        String htmlContent = String.format(
            "<html>" +
            "<body style='font-family: Arial, sans-serif; padding: 20px; background-color: #f5f5f5;'>" +
            "<div style='max-width: 600px; margin: 0 auto; background-color: white; padding: 30px; border-radius: 10px;'>" +
            "<h2 style='color: #4CAF50; margin-top: 0;'>Đơn hàng đã được giao thành công!</h2>" +
            "<p>Xin chào Quý khách,</p>" +
            "<p>Chúng tôi rất vui thông báo rằng đơn hàng của bạn đã được giao thành công.</p>" +
            "<div style='background-color: #e8f5e9; padding: 15px; border-radius: 5px; margin: 20px 0; border-left: 4px solid #4CAF50;'>" +
            "<p style='margin: 5px 0;'><strong>Mã đơn hàng:</strong> #%s</p>" +
            "<p style='margin: 5px 0;'><strong>Ngày giao:</strong> %s</p>" +
            "<p style='margin: 5px 0;'><strong>Trạng thái:</strong> <span style='color: %s; font-weight: bold;'>%s</span></p>" +
            "<p style='margin: 5px 0;'><strong>Trạng thái thanh toán:</strong> <span style='color: %s; font-weight: bold;'>%s</span></p>" +
            "<p style='margin: 5px 0;'><strong>Phương thức thanh toán:</strong> %s</p>" +
            "<p style='margin: 5px 0;'><strong>Tổng tiền:</strong> <span style='color: #e91e63; font-size: 18px; font-weight: bold;'>%,.0f VNĐ</span></p>" +
            "</div>" +
            "<h3 style='color: #333; border-bottom: 2px solid #2196F3; padding-bottom: 10px;'>Địa chỉ giao hàng</h3>" +
            "<p>%s</p>" +
            "<h3 style='color: #333; border-bottom: 2px solid #2196F3; padding-bottom: 10px;'>Chi tiết đơn hàng</h3>" +
            "%s" +
            "<div style='text-align: right; margin-top: 20px; padding-top: 20px; border-top: 2px solid #eee;'>" +
            "<p style='font-size: 20px;'><strong>Tổng cộng: <span style='color: #e91e63;'>%,.0f VNĐ</span></strong></p>" +
            "</div>" +
            "<p style='margin-top: 30px; color: #666;'>Cảm ơn bạn đã tin tưởng và sử dụng dịch vụ của MiniStore.</p>" +
            "<p>Nếu có bất kỳ thắc mắc nào, vui lòng liên hệ với chúng tôi.</p>" +
            "<p style='margin-top: 20px;'>Trân trọng,<br><strong>Đội ngũ MiniStore</strong></p>" +
            "</div>" +
            "</body>" +
            "</html>",
            request.getOrderNumber(),
            request.getDeliveryDate() != null ? request.getDeliveryDate() : "N/A",
            statusColor, statusText,
            paymentStatusColor, paymentStatusText,
            paymentMethodText,
            request.getTotalAmount(),
            shippingAddressFull.length() > 0 ? shippingAddressFull.toString() : "N/A",
            itemsHtml.toString(),
            request.getTotalAmount()
        );
        
        String textContent = String.format(
            "Đơn hàng đã được giao thành công!\n\n" +
            "Xin chào Quý khách,\n\n" +
            "Chúng tôi rất vui thông báo rằng đơn hàng của bạn đã được giao thành công.\n\n" +
            "Mã đơn hàng: #%s\n" +
            "Ngày giao: %s\n" +
            "Trạng thái: %s\n" +
            "Trạng thái thanh toán: %s\n" +
            "Phương thức thanh toán: %s\n" +
            "Tổng tiền: %,.0f VNĐ\n\n" +
            "Địa chỉ giao hàng:\n%s\n\n" +
            "Chi tiết đơn hàng:\n%s\n" +
            "Tổng cộng: %,.0f VNĐ\n\n" +
            "Cảm ơn bạn đã tin tưởng và sử dụng dịch vụ của MiniStore.\n\n" +
            "Nếu có bất kỳ thắc mắc nào, vui lòng liên hệ với chúng tôi.\n\n" +
            "Trân trọng,\nĐội ngũ MiniStore",
            request.getOrderNumber(),
            request.getDeliveryDate() != null ? request.getDeliveryDate() : "N/A",
            statusText,
            paymentStatusText,
            paymentMethodText,
            request.getTotalAmount(),
            shippingAddressFull.length() > 0 ? shippingAddressFull.toString() : "N/A",
            itemsText.toString(),
            request.getTotalAmount()
        );

        return sendEmail(request.getEmail(), subject, textContent, htmlContent);
    }

    /**
     * Gửi email thanh toán thành công
     */
    public EmailResponse sendPaymentSuccessEmail(PaymentSuccessEmailRequest request) {
        String subject = "Thanh toán thành công - Đơn hàng #" + request.getOrderNumber();
        StringBuilder shippingAddressFull = new StringBuilder();
        if (request.getShippingAddress() != null && !request.getShippingAddress().isEmpty()) {
            shippingAddressFull.append(request.getShippingAddress());
        }
        if (request.getShippingWard() != null && !request.getShippingWard().isEmpty()) {
            if (shippingAddressFull.length() > 0) shippingAddressFull.append(", ");
            shippingAddressFull.append(request.getShippingWard());
        }
        if (request.getShippingDistrict() != null && !request.getShippingDistrict().isEmpty()) {
            if (shippingAddressFull.length() > 0) shippingAddressFull.append(", ");
            shippingAddressFull.append(request.getShippingDistrict());
        }
        if (request.getShippingCity() != null && !request.getShippingCity().isEmpty()) {
            if (shippingAddressFull.length() > 0) shippingAddressFull.append(", ");
            shippingAddressFull.append(request.getShippingCity());
        }
        
        String paymentMethodText = getPaymentMethodText(request.getPaymentMethod());
        String statusText = getStatusText(request.getStatus());
        String statusColor = getStatusColor(request.getStatus());
        StringBuilder itemsHtml = new StringBuilder();
        if (request.getOrderItems() != null && !request.getOrderItems().isEmpty()) {
            itemsHtml.append("<table style='width: 100%%; border-collapse: collapse; margin: 20px 0;'>");
            itemsHtml.append("<thead><tr style='background-color: #f5f5f5;'>");
            itemsHtml.append("<th style='padding: 10px; text-align: left; border: 1px solid #ddd;'>Sản phẩm</th>");
            itemsHtml.append("<th style='padding: 10px; text-align: center; border: 1px solid #ddd;'>SL</th>");
            itemsHtml.append("<th style='padding: 10px; text-align: right; border: 1px solid #ddd;'>Đơn giá</th>");
            itemsHtml.append("<th style='padding: 10px; text-align: right; border: 1px solid #ddd;'>Thành tiền</th>");
            itemsHtml.append("</tr></thead><tbody>");
            
            for (PaymentSuccessEmailRequest.OrderItemInfo item : request.getOrderItems()) {
                itemsHtml.append("<tr>");
                String productInfo = item.getProductName();
                if (item.getSize() != null && !item.getSize().isEmpty()) {
                    productInfo += " - Size: " + item.getSize();
                }
                if (item.getColor() != null && !item.getColor().isEmpty()) {
                    productInfo += " - Màu: " + item.getColor();
                }
                itemsHtml.append(String.format(
                    "<td style='padding: 10px; border: 1px solid #ddd;'>%s</td>" +
                    "<td style='padding: 10px; text-align: center; border: 1px solid #ddd;'>%d</td>" +
                    "<td style='padding: 10px; text-align: right; border: 1px solid #ddd;'>%,.0f VNĐ</td>" +
                    "<td style='padding: 10px; text-align: right; border: 1px solid #ddd;'>%,.0f VNĐ</td>",
                    productInfo, item.getQuantity(), item.getUnitPrice(), item.getTotalPrice()
                ));
                itemsHtml.append("</tr>");
            }
            itemsHtml.append("</tbody></table>");
        }
        
        StringBuilder itemsText = new StringBuilder();
        if (request.getOrderItems() != null && !request.getOrderItems().isEmpty()) {
            for (PaymentSuccessEmailRequest.OrderItemInfo item : request.getOrderItems()) {
                String productInfo = item.getProductName();
                if (item.getSize() != null && !item.getSize().isEmpty()) {
                    productInfo += " - Size: " + item.getSize();
                }
                if (item.getColor() != null && !item.getColor().isEmpty()) {
                    productInfo += " - Màu: " + item.getColor();
                }
                itemsText.append(String.format(
                    "- %s (SL: %d) - %,.0f VNĐ x %d = %,.0f VNĐ\n",
                    productInfo, item.getQuantity(), item.getUnitPrice(), 
                    item.getQuantity(), item.getTotalPrice()
                ));
            }
        }
        
        String htmlContent = String.format(
            "<html>" +
            "<body style='font-family: Arial, sans-serif; padding: 20px; background-color: #f5f5f5;'>" +
            "<div style='max-width: 600px; margin: 0 auto; background-color: white; padding: 30px; border-radius: 10px;'>" +
            "<h2 style='color: #4CAF50; margin-top: 0;'>Thanh toán thành công!</h2>" +
            "<p>Xin chào Quý khách,</p>" +
            "<p>Cảm ơn bạn đã thanh toán đơn hàng tại MiniStore.</p>" +
            "<div style='background-color: #e8f5e9; padding: 15px; border-radius: 5px; margin: 20px 0; border-left: 4px solid #4CAF50;'>" +
            "<p style='margin: 5px 0;'><strong>Mã đơn hàng:</strong> #%s</p>" +
            "<p style='margin: 5px 0;'><strong>Mã giao dịch:</strong> %s</p>" +
            "<p style='margin: 5px 0;'><strong>Phương thức thanh toán:</strong> %s</p>" +
            "<p style='margin: 5px 0;'><strong>Trạng thái:</strong> <span style='color: %s; font-weight: bold;'>%s</span></p>" +
            "<p style='margin: 5px 0;'><strong>Số tiền:</strong> <span style='color: #e91e63; font-size: 18px; font-weight: bold;'>%,.0f VNĐ</span></p>" +
            "</div>" +
            "<h3 style='color: #333; border-bottom: 2px solid #2196F3; padding-bottom: 10px;'>Thông tin người nhận</h3>" +
            "<p><strong>Họ tên:</strong> %s</p>" +
            "<p><strong>Số điện thoại:</strong> %s</p>" +
            "<h3 style='color: #333; border-bottom: 2px solid #2196F3; padding-bottom: 10px;'>Địa chỉ giao hàng</h3>" +
            "<p>%s</p>" +
            "<h3 style='color: #333; border-bottom: 2px solid #2196F3; padding-bottom: 10px;'>Chi tiết đơn hàng</h3>" +
            "%s" +
            "<div style='text-align: right; margin-top: 20px; padding-top: 20px; border-top: 2px solid #eee;'>" +
            "<p style='font-size: 20px;'><strong>Tổng cộng: <span style='color: #e91e63;'>%,.0f VNĐ</span></strong></p>" +
            "</div>" +
            "<p style='margin-top: 30px; color: #666;'>Đơn hàng của bạn đã được xác nhận và sẽ được xử lý trong thời gian sớm nhất.</p>" +
            "<p style='margin-top: 20px;'>Trân trọng,<br><strong>Đội ngũ MiniStore</strong></p>" +
            "</div>" +
            "</body>" +
            "</html>",
            request.getOrderNumber(),
            request.getTransactionId() != null ? request.getTransactionId() : "N/A",
            paymentMethodText,
            statusColor, statusText,
            request.getTotalAmount(),
            request.getRecipientName() != null ? request.getRecipientName() : "N/A",
            request.getRecipientPhone() != null ? request.getRecipientPhone() : "N/A",
            shippingAddressFull.toString(),
            itemsHtml.toString(),
            request.getTotalAmount()
        );
        
        String textContent = String.format(
            "Thanh toán thành công!\n\n" +
            "Xin chào Quý khách,\n\n" +
            "Cảm ơn bạn đã thanh toán đơn hàng tại MiniStore.\n\n" +
            "Mã đơn hàng: #%s\n" +
            "Mã giao dịch: %s\n" +
            "Phương thức thanh toán: %s\n" +
            "Trạng thái: %s\n" +
            "Số tiền: %,.0f VNĐ\n\n" +
            "Thông tin người nhận:\n" +
            "- Họ tên: %s\n" +
            "- Số điện thoại: %s\n\n" +
            "Địa chỉ giao hàng:\n%s\n\n" +
            "Chi tiết đơn hàng:\n%s\n" +
            "Tổng cộng: %,.0f VNĐ\n\n" +
            "Đơn hàng của bạn đã được xác nhận và sẽ được xử lý trong thời gian sớm nhất.\n\n" +
            "Trân trọng,\nĐội ngũ MiniStore",
            request.getOrderNumber(),
            request.getTransactionId() != null ? request.getTransactionId() : "N/A",
            paymentMethodText,
            statusText,
            request.getTotalAmount(),
            request.getRecipientName() != null ? request.getRecipientName() : "N/A",
            request.getRecipientPhone() != null ? request.getRecipientPhone() : "N/A",
            shippingAddressFull.toString(),
            itemsText.toString(),
            request.getTotalAmount()
        );

        return sendEmail(request.getEmail(), subject, textContent, htmlContent);
    }

    /**
     * Gửi email đặt lại mật khẩu
     */
    public EmailResponse sendResetPasswordEmail(ResetPasswordEmailRequest request) {
        String subject = "Đặt lại mật khẩu - MiniStore";
        
        String htmlContent = String.format(
            "<html>" +
            "<body style='font-family: Arial, sans-serif; padding: 20px; background-color: #f5f5f5;'>" +
            "<div style='max-width: 600px; margin: 0 auto; background-color: white; padding: 30px; border-radius: 10px;'>" +
            "<h2 style='color: #2196F3; margin-top: 0;'>Đặt lại mật khẩu</h2>" +
            "<p>Xin chào <strong>%s</strong>,</p>" +
            "<p>Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản của bạn.</p>" +
            "<p>Vui lòng click vào link bên dưới để đặt lại mật khẩu:</p>" +
            "<div style='text-align: center; margin: 30px 0;'>" +
            "<a href='%s' style='display: inline-block; padding: 15px 30px; background-color: #2196F3; color: white; text-decoration: none; border-radius: 5px; font-weight: bold;'>Đặt lại mật khẩu</a>" +
            "</div>" +
            "<p style='color: #666; font-size: 12px;'>Hoặc copy link sau vào trình duyệt:</p>" +
            "<p style='color: #2196F3; word-break: break-all; font-size: 12px;'>%s</p>" +
            "<p style='color: #f44336; margin-top: 20px;'><strong>Lưu ý:</strong> Link này chỉ có hiệu lực trong 24 giờ. Nếu bạn không yêu cầu đặt lại mật khẩu, vui lòng bỏ qua email này.</p>" +
            "<p style='margin-top: 30px;'>Trân trọng,<br><strong>Đội ngũ MiniStore</strong></p>" +
            "</div>" +
            "</body>" +
            "</html>",
            request.getUsername() != null ? request.getUsername() : "Quý khách",
            request.getResetUrl() != null ? request.getResetUrl() : "",
            request.getResetUrl() != null ? request.getResetUrl() : ""
        );
        
        String textContent = String.format(
            "Đặt lại mật khẩu\n\n" +
            "Xin chào %s,\n\n" +
            "Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản của bạn.\n\n" +
            "Vui lòng truy cập link sau để đặt lại mật khẩu:\n%s\n\n" +
            "Lưu ý: Link này chỉ có hiệu lực trong 24 giờ. Nếu bạn không yêu cầu đặt lại mật khẩu, vui lòng bỏ qua email này.\n\n" +
            "Trân trọng,\nĐội ngũ MiniStore",
            request.getUsername() != null ? request.getUsername() : "Quý khách",
            request.getResetUrl() != null ? request.getResetUrl() : ""
        );

        return sendEmail(request.getEmail(), subject, textContent, htmlContent);
    }

    private String getStatusText(String status) {
        if (status == null) return "Chờ xác nhận";
        switch (status.toUpperCase()) {
            case "PENDING": return "Chờ xác nhận";
            case "CONFIRMED": return "Đã xác nhận";
            case "SHIPPING": return "Đang giao hàng";
            case "DELIVERED": return "Đã giao hàng";
            case "CANCELLED": return "Đã hủy";
            case "PAID": return "Đã thanh toán";
            case "UNPAID": return "Chưa thanh toán";
            default: return status;
        }
    }

    private String getStatusColor(String status) {
        if (status == null) return "#FF9800";
        switch (status.toUpperCase()) {
            case "PENDING": return "#FF9800";
            case "CONFIRMED": return "#2196F3";
            case "SHIPPING": return "#9C27B0";
            case "DELIVERED": return "#4CAF50";
            case "CANCELLED": return "#F44336";
            case "PAID": return "#4CAF50";
            case "UNPAID": return "#F44336";
            default: return "#666";
        }
    }

    private String getPaymentMethodText(String paymentMethod) {
        if (paymentMethod == null) return "N/A";
        switch (paymentMethod.toUpperCase()) {
            case "COD": return "Thanh toán khi nhận hàng (COD)";
            case "VNPAY": return "VNPay";
            case "BANK_TRANSFER": return "Chuyển khoản ngân hàng";
            default: return paymentMethod;
        }
    }

    private String getPaymentStatusText(String paymentStatus) {
        if (paymentStatus == null) return "Chưa thanh toán";
        switch (paymentStatus.toUpperCase()) {
            case "PAID": return "Đã thanh toán";
            case "UNPAID": return "Chưa thanh toán";
            default: return paymentStatus;
        }
    }

    private String getPaymentStatusColor(String paymentStatus) {
        if (paymentStatus == null) return "#F44336";
        switch (paymentStatus.toUpperCase()) {
            case "PAID": return "#4CAF50";
            case "UNPAID": return "#F44336";
            default: return "#666";
        }
    }
}

