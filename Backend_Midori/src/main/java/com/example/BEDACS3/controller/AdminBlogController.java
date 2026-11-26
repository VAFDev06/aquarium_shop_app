package com.example.BEDACS3.controller;

import com.example.BEDACS3.Config.FileStorageUtil;
import com.example.BEDACS3.Repository.BlogRepository;
import com.example.BEDACS3.Repository.entity.BlogEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/blogs")
@CrossOrigin("*")
public class AdminBlogController {

    @Autowired
    private BlogRepository blogRepository;

    @GetMapping
    public ResponseEntity<?> getAllBlogs() {
        return ResponseEntity.ok(blogRepository.findAllAdmin());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getBlogById(@PathVariable int id) {
        BlogEntity b = blogRepository.findById(id);
        if (b == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(b);
    }

    // Upload Blog Image
    @PostMapping(value = "/upload-image", consumes = "multipart/form-data")
    public ResponseEntity<?> uploadBlogImage(@RequestParam("image") MultipartFile imageFile) {
        try {
            if (imageFile == null || imageFile.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Image file is empty"));
            }
            String fileName = saveFile(imageFile);
            return ResponseEntity.ok(Map.of("success", true, "imageUrl", fileName));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> createBlog(@RequestBody BlogEntity blog) {
        int newId = blogRepository.insert(blog);
        if (newId > 0) {
            return ResponseEntity.ok(Map.of("success", true, "id", newId, "message", "Blog created successfully"));
        }
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Failed to create blog"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateBlog(@PathVariable int id, @RequestBody BlogEntity blog) {
        blog.setId(id);
        boolean ok = blogRepository.update(blog);
        return ok ? ResponseEntity.ok(Map.of("success", true, "message", "Blog updated successfully"))
                  : ResponseEntity.badRequest().body(Map.of("success", false, "message", "Failed to update blog"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteBlog(@PathVariable int id) {
        boolean ok = blogRepository.delete(id);
        return ok ? ResponseEntity.ok(Map.of("success", true, "message", "Blog deleted successfully"))
                  : ResponseEntity.badRequest().body(Map.of("success", false, "message", "Failed to delete blog"));
    }

    private String saveFile(MultipartFile file) throws IOException {
        return FileStorageUtil.saveImage(file);
    }
}
