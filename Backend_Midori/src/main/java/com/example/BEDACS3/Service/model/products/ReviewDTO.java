package com.example.BEDACS3.Service.model.products;

import java.sql.Timestamp;

public class ReviewDTO {
    private int productId;
    private String reviewerName;
    private Timestamp createdAt;
    private int rating;
    private String comment;
    private String image;
    private java.util.List<String> images = new java.util.ArrayList<>();

    public ReviewDTO() {
    }

    public ReviewDTO(int productId, String reviewerName, Timestamp createdAt, int rating, String comment, String image) {
        this.productId = productId;
        this.reviewerName = reviewerName;
        this.createdAt = createdAt;
        this.rating = rating;
        this.comment = comment;
        setImage(image);
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
        this.images = new java.util.ArrayList<>();
        if (image != null && !image.trim().isEmpty()) {
            String[] parts = image.split(",");
            for (String p : parts) {
                if (!p.trim().isEmpty()) {
                    this.images.add(p.trim());
                }
            }
        }
    }

    public java.util.List<String> getImages() {
        return images;
    }

    public void setImages(java.util.List<String> images) {
        this.images = images != null ? images : new java.util.ArrayList<>();
        if (!this.images.isEmpty() && (this.image == null || this.image.isBlank())) {
            this.image = this.images.get(0);
        }
    }
}
