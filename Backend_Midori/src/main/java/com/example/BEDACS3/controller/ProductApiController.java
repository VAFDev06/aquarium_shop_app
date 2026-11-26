package com.example.BEDACS3.controller;

import com.example.BEDACS3.Config.FileStorageUtil;
import com.example.BEDACS3.Repository.impl.productRepositoryImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@CrossOrigin("*")
public class ProductApiController {

    @Autowired
    private productRepositoryImpl productRepository;

    @PostMapping("/add")
    public ResponseEntity<?> addProduct(
            @RequestParam("name") String name,
            @RequestParam("price") int price,
            @RequestParam("quantity") int quantity,
            @RequestParam("categoryId") int categoryId,
            @RequestParam(
                    value = "description",
                    required = false,
                    defaultValue = ""
            ) String description,
            MultipartHttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {

            // 1. Save product information and get the product ID
            int productId = productRepository.insertProductAndGetId(
                    name,
                    description,
                    price,
                    quantity,
                    categoryId
            );

            if (productId > 0) {

                int count = 0;

                // 2. Get all files from the request
                // (thumbnail, img1, img2, img3...)
                Map<String, MultipartFile> fileMap =
                        request.getFileMap();

                for (MultipartFile file : fileMap.values()) {

                    if (!file.isEmpty()) {

                        // Save the physical file to upload/
                        String fileName = saveFile(file);

                        // Save image path to product_images
                        // associated with the product ID
                        productRepository.insertImageRelative(
                                fileName,
                                productId
                        );

                        count++;
                    }
                }

                response.put("success", true);
                response.put(
                        "message",
                        "Product #" + productId +
                                " was added successfully with " +
                                count + " image(s)."
                );

                return ResponseEntity.ok(response);

            } else {

                response.put("success", false);
                response.put(
                        "message",
                        "Failed to create the product in the database."
                );

                return ResponseEntity
                        .badRequest()
                        .body(response);
            }

        } catch (Exception e) {

            response.put("success", false);
            response.put(
                    "message",
                    "Server error: " + e.getMessage()
            );

            return ResponseEntity
                    .status(500)
                    .body(response);
        }
    }

    // Helper method to save files safely to the configured upload directory
    private String saveFile(MultipartFile file) throws IOException {
        return FileStorageUtil.saveImage(file);
    }
}