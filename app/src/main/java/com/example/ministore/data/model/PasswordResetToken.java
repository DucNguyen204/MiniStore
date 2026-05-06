package com.example.ministore.data.model;

import java.util.Date;

/**
 * Model cho token reset password trong Firestore
 */
public class PasswordResetToken {
    public String token;
    public String userFirebaseDocumentId;
    public String email;
    public Date createdAt;
    public Date expiresAt;
    public boolean used;
    public String firebaseDocumentId;
    
    public PasswordResetToken() {
    }
    
    public PasswordResetToken(String token, String userFirebaseDocumentId, String email, Date expiresAt) {
        this.token = token;
        this.userFirebaseDocumentId = userFirebaseDocumentId;
        this.email = email;
        this.createdAt = new Date();
        this.expiresAt = expiresAt;
        this.used = false;
    }
    
    public boolean isValid() {
        if (used) return false;
        if (expiresAt == null) return false;
        return new Date().before(expiresAt);
    }
}

