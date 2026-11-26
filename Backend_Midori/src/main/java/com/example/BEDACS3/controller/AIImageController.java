package com.example.BEDACS3.controller;

import com.example.BEDACS3.Service.GeminiService;
import com.example.BEDACS3.Service.model.products.productDetailDTO;
import com.example.BEDACS3.Service.productDetailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@CrossOrigin("*")
public class AIImageController {

    @Autowired
    private GeminiService geminiService;

    @Autowired
    private productDetailService productDetailService;

    @PostMapping("/recognize-image")
    public ResponseEntity<?> recognizeImage(@RequestParam("image") MultipartFile imageFile) {
        try {
            if (imageFile.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Image file is required"));
            }

            byte[] imageBytes = imageFile.getBytes();

            // Call Gemini Vision to identify product IDs
            List<Map<String, Object>> matchedProducts = geminiService.recognizeProductImage(imageBytes);

            if (matchedProducts.isEmpty()) {
                return ResponseEntity.ok(Map.of("success", false, "message", "No matching products found in image", "products", new ArrayList<>()));
            }

            // Fetch full product details from DB for each matched product
            List<productDetailDTO> resultList = new ArrayList<>();
            for (Map<String, Object> match : matchedProducts) {
                int productId = (Integer) match.get("productId");
                try {
                    productDetailDTO detail = productDetailService.getProductDetailById(productId);
                    if (detail != null) {
                        resultList.add(detail);
                    }
                } catch (Exception ignored) {}
            }

            return ResponseEntity.ok(Map.of("success", true, "products", resultList));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Server error: " + e.getMessage()));
        }
    }
}
