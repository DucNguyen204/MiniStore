package com.example.vnpay_backend.dto;

public class ResetPasswordEmailRequest {
    private String email;
    private String username;
    private String resetToken;
    private String resetUrl;

    public ResetPasswordEmailRequest() {
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getResetToken() { return resetToken; }
    public void setResetToken(String resetToken) { this.resetToken = resetToken; }
    
    public String getResetUrl() { return resetUrl; }
    public void setResetUrl(String resetUrl) { this.resetUrl = resetUrl; }
}

