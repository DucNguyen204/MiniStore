package com.example.ministore.data.model;

/**
 * Model đại diện cho sản phẩm
 */
public class Product {
    public int id;
    public String firebaseDocumentId;
    public String name;
    public String description;
    public double price;
    public String imageUrl;
    public int stock;
    public int categoryId;
    public String categoryFirebaseId;
    public boolean isActive;
    public long createdAt;
    public long updatedAt;
    
    public Product() {}
    
    public Product(String name, String description, double price, String imageUrl, int stock, int categoryId) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.imageUrl = imageUrl;
        this.stock = stock;
        this.categoryId = categoryId;
        this.isActive = true;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }
}
