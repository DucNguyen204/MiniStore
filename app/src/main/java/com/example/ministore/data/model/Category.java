package com.example.ministore.data.model;

/**
 * Model đại diện cho danh mục sản phẩm
 */
public class Category {
    public int id;
    public String firebaseDocumentId;
    public String name;
    public String description;
    public String imageUrl;
    public boolean isActive;
    public long createdAt;
    public long updatedAt;
    
    public Category() {}
    
    public Category(String name, String description, String imageUrl) {
        this.name = name;
        this.description = description;
        this.imageUrl = imageUrl;
        this.isActive = true;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }
    
    @Override
    public String toString() {
        return name != null ? name : "";
    }
}
