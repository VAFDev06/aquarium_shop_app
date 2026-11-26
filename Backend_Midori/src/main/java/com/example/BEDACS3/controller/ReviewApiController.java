package com.example.BEDACS3.controller;

import com.example.BEDACS3.Config.FileStorageUtil;
import com.example.BEDACS3.Database.DatabaseDA;
import com.example.BEDACS3.Repository.impl.UserRepositoryImpl;
import com.example.BEDACS3.Repository.impl.reviewRepositoryImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@CrossOrigin("*")
public class ReviewApiController {

    @Autowired
    private reviewRepositoryImpl reviewRepo;

    @Autowired
    private UserRepositoryImpl userRepo;

    @PostMapping("/add")
    public ResponseEntity<?> addReview(
            @RequestParam("productId") int productId,
            @RequestParam("orderId") int orderId,
            @RequestParam("rating") int rating,
            @RequestParam(
                    value = "comment",
                    required = false,
                    defaultValue = ""
            ) String comment,
            @RequestParam(
                    value = "images",
                    required = false
            ) List<MultipartFile> imageFiles,
            @RequestParam(
                    value = "image",
                    required = false
            ) MultipartFile singleImageFile) {

        try {
            // 1. Authenticated user validation
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();
            String email = authentication.getName();
            int userId = userRepo.findByEmail(email).getId();

            // 2. Validate rating range (1 - 5)
            if (rating < 1 || rating > 5) {
                return ResponseEntity.badRequest().body("Rating must be between 1 and 5 stars.");
            }

            // 3. Database validations: Order exists, belongs to user, completed, and product belongs to order
            try (Connection conn = DatabaseDA.getConnection()) {
                String orderSql = "SELECT userId, deliveryStatus, status FROM orders WHERE id = ?";
                try (PreparedStatement psOrder = conn.prepareStatement(orderSql)) {
                    psOrder.setInt(1, orderId);
                    try (ResultSet rsOrder = psOrder.executeQuery()) {
                        if (!rsOrder.next()) {
                            return ResponseEntity.badRequest().body("Order #" + orderId + " does not exist.");
                        }
                        int orderUserId = rsOrder.getInt("userId");
                        String deliveryStatus = rsOrder.getString("deliveryStatus");
                        String orderStatus = rsOrder.getString("status");

                        if (orderUserId != userId) {
                            return ResponseEntity.badRequest().body("You cannot review an order that does not belong to you.");
                        }

                        boolean isCompleted = (deliveryStatus != null && (
                                deliveryStatus.equalsIgnoreCase("completed") ||
                                deliveryStatus.equalsIgnoreCase("delivered") ||
                                deliveryStatus.equalsIgnoreCase("delivered_to_reception"))) ||
                                (orderStatus != null && orderStatus.equalsIgnoreCase("completed"));

                        if (!isCompleted) {
                            return ResponseEntity.badRequest().body("You can only review products from completed orders.");
                        }
                    }
                }

                // Verify product was purchased in this order
                String detailSql = "SELECT COUNT(*) FROM orderdetails WHERE orderId = ? AND productId = ?";
                try (PreparedStatement psDetail = conn.prepareStatement(detailSql)) {
                    psDetail.setInt(1, orderId);
                    psDetail.setInt(2, productId);
                    try (ResultSet rsDetail = psDetail.executeQuery()) {
                        if (!rsDetail.next() || rsDetail.getInt(1) == 0) {
                            return ResponseEntity.badRequest().body("This product was not purchased in order #" + orderId + ".");
                        }
                    }
                }
            }

            // 4. Prevent duplicate reviews for same product in same order
            if (reviewRepo.hasReviewed(userId, productId, orderId)) {
                return ResponseEntity.badRequest().body("You have already reviewed this product for this order!");
            }

            // 5. Save images (supports multiple images up to 5)
            List<String> savedNames = new ArrayList<>();

            if (imageFiles != null) {
                for (MultipartFile f : imageFiles) {
                    if (f != null && !f.isEmpty() && savedNames.size() < 5) {
                        savedNames.add(saveUploadedImage(f));
                    }
                }
            }

            if (singleImageFile != null && !singleImageFile.isEmpty() && savedNames.size() < 5) {
                savedNames.add(saveUploadedImage(singleImageFile));
            }

            String finalImageNames = savedNames.isEmpty() ? null : String.join(",", savedNames);

            // 6. Save the review to the database
            boolean success = reviewRepo.insertReview(
                    userId,
                    productId,
                    orderId,
                    rating,
                    comment,
                    finalImageNames
            );

            if (success) {
                return ResponseEntity.ok("Review submitted successfully!");
            } else {
                return ResponseEntity.badRequest().body("Failed to save the review to the database.");
            }

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Server error: " + e.getMessage());
        }
    }

    private String saveUploadedImage(MultipartFile file) throws Exception {
        return FileStorageUtil.saveImage(file);
    }
}