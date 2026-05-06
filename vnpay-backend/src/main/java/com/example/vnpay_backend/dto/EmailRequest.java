package com.example.vnpay_backend.dto;

public class EmailRequest {
    private String to;
    private String subject;
    private String textContent;
    private String htmlContent;

    public EmailRequest() {
    }

    public EmailRequest(String to, String subject, String textContent, String htmlContent) {
        this.to = to;
        this.subject = subject;
        this.textContent = textContent;
        this.htmlContent = htmlContent;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getTextContent() {
        return textContent;
    }

    public void setTextContent(String textContent) {
        this.textContent = textContent;
    }

    public String getHtmlContent() {
        return htmlContent;
    }

    public void setHtmlContent(String htmlContent) {
        this.htmlContent = htmlContent;
    }
}

