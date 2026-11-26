package com.example.BEDACS3.Service.impl;

import com.example.BEDACS3.Repository.BlogRepository;
import com.example.BEDACS3.Repository.CategoryBlogRepository;
import com.example.BEDACS3.Repository.entity.BlogEntity;
import com.example.BEDACS3.Repository.entity.CategoryBlogEntity;
import com.example.BEDACS3.Service.BlogService;
import com.example.BEDACS3.Service.model.blog.BlogDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class BlogServiceImpl implements BlogService {

    @Autowired
    private BlogRepository blogRepository;

    @Autowired
    private CategoryBlogRepository categoryBlogRepository;

    @Override
    public List<BlogDTO> getAllBlogs() {

        // 1. Get all entities from the Blogs table
        List<BlogEntity> listEntities =
                blogRepository.getAllBlogs();

        // 2. Create an empty list to store DTOs
        List<BlogDTO> listDTOs =
                new ArrayList<>();

        // 3. Process each entity and combine the data
        for (BlogEntity entity : listEntities) {

            BlogDTO dto = new BlogDTO();

            // Copy basic properties to the DTO
            dto.setId(entity.getId());
            dto.setTitle(entity.getTitle());
            dto.setDescription(entity.getDescription());
            dto.setContent(entity.getContent());
            dto.setImage(entity.getImage());
            dto.setCategoryId(entity.getCategoryId());
            dto.setCreatedAt(entity.getCreatedAt());

            // --- Add category name ---
            if (entity.getCategoryId() != null) {

                // Call the second repository to find the category
                CategoryBlogEntity categoryEntity =
                        categoryBlogRepository.findById(
                                entity.getCategoryId()
                        );

                if (categoryEntity != null) {

                    // Add category name to the DTO
                    dto.setCategoryName(
                            categoryEntity.getName()
                    );

                } else {

                    dto.setCategoryName(
                            "Uncategorized"
                    );
                }

            } else {

                dto.setCategoryName(
                        "Uncategorized"
                );
            }

            // Add the completed DTO to the list
            listDTOs.add(dto);
        }

        return listDTOs;
    }
}