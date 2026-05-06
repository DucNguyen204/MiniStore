package com.example.vnpay_backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;

/**
 * Controller để xử lý các redirect links
 */
@RestController
@RequestMapping("/api")
public class RedirectController {

    /**
     * Endpoint redirect để mở app từ link reset password
     */
    @GetMapping("/reset-password")
    public ResponseEntity<String> redirectToResetPassword(@RequestParam String token) {
        String deepLink = "ministore://reset-password?token=" + token;
        String html = "<!DOCTYPE html>\n" +
            "<html>\n" +
            "<head>\n" +
            "    <meta charset=\"UTF-8\">\n" +
            "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
            "    <title>Đặt lại mật khẩu - MiniStore</title>\n" +
            "    <style>\n" +
            "        body { font-family: Arial, sans-serif; text-align: center; padding: 50px; background-color: #f5f5f5; }\n" +
            "        .container { max-width: 500px; margin: 0 auto; background: white; padding: 30px; border-radius: 10px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }\n" +
            "        h1 { color: #2196F3; }\n" +
            "        .button { display: inline-block; padding: 15px 30px; background-color: #2196F3; color: white; text-decoration: none; border-radius: 5px; margin-top: 20px; }\n" +
            "        .button:hover { background-color: #1976D2; }\n" +
            "    </style>\n" +
            "</head>\n" +
            "<body>\n" +
            "    <div class=\"container\">\n" +
            "        <h1>Đang mở ứng dụng...</h1>\n" +
            "        <p>Nếu ứng dụng không tự động mở, vui lòng click vào nút bên dưới:</p>\n" +
            "        <a href=\"" + deepLink + "\" class=\"button\">Mở ứng dụng MiniStore</a>\n" +
            "        <p style=\"margin-top: 30px; color: #666; font-size: 14px;\">Nếu bạn chưa cài đặt ứng dụng, vui lòng cài đặt từ Google Play Store hoặc App Store.</p>\n" +
            "    </div>\n" +
            "    <script>\n" +
            "        window.location.href = \"" + deepLink + "\";\n" +
            "        setTimeout(function() {\n" +
            "            document.querySelector('.container h1').textContent = 'Không thể mở ứng dụng';\n" +
            "            document.querySelector('.container p').textContent = 'Vui lòng click vào nút bên dưới hoặc mở ứng dụng MiniStore thủ công.';\n" +
            "        }, 2000);\n" +
            "    </script>\n" +
            "</body>\n" +
            "</html>";
        
        return ResponseEntity.ok()
            .header("Content-Type", "text/html; charset=UTF-8")
            .body(html);
    }
}

