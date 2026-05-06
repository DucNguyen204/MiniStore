package com.example.ministore.data.model;

/**
 * Model đại diện cho đánh giá sản phẩm
 */
public class Review {
    public String firebaseDocumentId;
    public String userFirebaseDocumentId;
    public String productFirebaseDocumentId;
    public String orderFirebaseDocumentId;
    public int rating;
    public String comment;
    public String imageUrl;
    public boolean isVerified;
    public long createdAt;
    public long updatedAt;
    
    public Review() {}
    
    public Review(String userFirebaseDocumentId, String productFirebaseDocumentId, String orderFirebaseDocumentId, int rating, String comment) {
        this.userFirebaseDocumentId = userFirebaseDocumentId;
        this.productFirebaseDocumentId = productFirebaseDocumentId;
        this.orderFirebaseDocumentId = orderFirebaseDocumentId;
        this.rating = rating;
        this.comment = comment;
        this.isVerified = false;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }
}
