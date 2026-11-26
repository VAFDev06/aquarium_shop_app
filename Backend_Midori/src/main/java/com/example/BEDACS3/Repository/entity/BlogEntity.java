package com.example.BEDACS3.Repository.entity;

import java.sql.Timestamp;

public class BlogEntity {
    private int id;
    private String title;
    private String description;
    private String content;
    private String image;
    private Integer categoryId;
    private Timestamp createdAt;
    private Integer status = 1; // 1 = published, 0 = draft/unpublished
    private String author = "Admin";
    private Timestamp updatedAt;

    public BlogEntity() {
    }

    public BlogEntity(int id, String title, String description, String content, String image, Integer categoryId, Timestamp createdAt, Integer status, String author, Timestamp updatedAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.content = content;
        this.image = image;
        this.categoryId = categoryId;
        this.createdAt = createdAt;
        this.status = status;
        this.author = author;
        this.updatedAt = updatedAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
