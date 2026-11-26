package com.example.BEDACS3.Repository;

import com.example.BEDACS3.Repository.entity.BlogEntity;

import java.util.List;

public interface BlogRepository {
    List<BlogEntity> getAllBlogs();
    List<BlogEntity> findAllAdmin();
    BlogEntity findById(int id);
    int insert(BlogEntity blog);
    boolean update(BlogEntity blog);
    boolean delete(int id);
}
