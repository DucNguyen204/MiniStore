package com.example.ministore.data.model;

/**
 * Model đại diện cho địa chỉ giao hàng
 */
public class Address {
    public int id;
    public String firebaseDocumentId;
    public int userId;
    public String fullName;
    public String phone;
    public String address;
    public String city;
    public String district;
    public String ward;
    public String postalCode;
    public boolean isDefault;
    public long createdAt;
    public long updatedAt;
    
    public Address() {}
    
    public Address(int userId, String fullName, String phone, String address, String city, String district, String ward) {
        this.userId = userId;
        this.fullName = fullName;
        this.phone = phone;
        this.address = address;
        this.city = city;
        this.district = district;
        this.ward = ward;
        this.isDefault = false;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }
}
