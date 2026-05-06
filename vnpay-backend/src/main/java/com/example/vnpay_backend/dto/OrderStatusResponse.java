package com.example.vnpay_backend.dto;

public class OrderStatusResponse {
    private String status;

    public OrderStatusResponse(String status) {
        this.status = status;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

