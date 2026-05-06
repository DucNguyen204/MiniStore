package com.example.ministore.data.model;

/**
 * Model đại diện cho tài khoản người dùng
 */
public class UserAccount {
    public int id;
    public String firebaseDocumentId;
    public String username;
    public String email;
    public String password;
    public Role role;
    public String fullName;
    public String phone;
    public String avatar;
    public boolean isActive = true;
    public long createdAt;
    public long updatedAt;
    
    public UserAccount() {}
    
    public UserAccount(String username, String email, String password, Role role) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }
}
