package com.example.BEDACS3.Service;

import com.example.BEDACS3.Repository.*;
import com.example.BEDACS3.Repository.entity.productAiEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    @Autowired
    private productRepository repository;

    @Value("${app.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${app.gemini.api-url:https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent}")
    private String geminiApiUrl;

    // =========================================================
    // askAI with language support
    // =========================================================
    public String askAI(String userMessage, String language) {

        List<productAiEntity> listProducts = repository.getAllProducts();

        StringBuilder shopData = new StringBuilder();
        for (productAiEntity p : listProducts) {
            String catName = p.getCategoryName() != null ? p.getCategoryName() : "Khác";
            String description = p.getDescription() != null ? p.getDescription() : "Đang cập nhật";
            shopData.append("- Product Name: ").append(p.getName()).append("\n")
                    .append("  + Category: ").append(catName).append("\n")
                    .append("  + Price: ").append(p.getPrice()).append(" VND\n")
                    .append("  + Stock: ").append(p.getQuantity()).append(" items\n")
                    .append("  + Description: ").append(description).append("\n\n");
        }

        // Determine language instruction
        String langInstruction;
        if ("vi".equalsIgnoreCase(language)) {
            langInstruction = "Hãy trả lời bằng Tiếng Việt.";
        } else {
            langInstruction = "Please respond in English.";
        }

        String systemPrompt =
                "You are an extremely professional and friendly sales consultant "
                        + "of Midori Convenience Store. "
                        + "Your task is to advise customers based on the PRODUCT LIST below.\n\n"
                        + "MANDATORY RULES:\n"
                        + "1. NEVER make up products, prices, or benefits not in the list.\n"
                        + "2. If stock = 0, inform customer it's out of stock and suggest alternatives.\n"
                        + "3. If the product isn't available, apologize and introduce what is available.\n"
                        + "4. Keep answers concise, friendly, and well-formatted.\n\n"
                        + "--- PRODUCT LIST START ---\n"
                        + shopData.toString()
                        + "--- PRODUCT LIST END ---\n\n"
                        + langInstruction + "\n"
                        + "Customer said: '" + userMessage + "'\n"
                        + "Your response:";

        return callGeminiText(systemPrompt);
    }

    // Backward-compatible overload
    public String askAI(String userMessage) {
        return askAI(userMessage, "en");
    }

    // =========================================================
    // recognizeProductImage - Multimodal Vision
    // =========================================================
    public List<Map<String, Object>> recognizeProductImage(byte[] imageBytes) {
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            return result;
        }
        List<productAiEntity> allProducts = repository.getAllProducts();

        // Build product list as text for context
        StringBuilder productList = new StringBuilder();
        for (productAiEntity p : allProducts) {
            productList.append("- ID:").append(p.getId())
                       .append(", Name: ").append(p.getName()).append("\n");
        }

        String prompt = "Look at this image. From the following product list, identify which products appear in or match this image.\n"
                + "Product list:\n" + productList.toString() + "\n"
                + "Return ONLY a comma-separated list of matching product IDs (numbers). If no match, return NONE.";

        // Build multimodal request body
        Map<String, Object> textPart = new HashMap<>();
        textPart.put("text", prompt);

        Map<String, Object> imageData = new HashMap<>();
        imageData.put("mime_type", "image/jpeg");
        imageData.put("data", Base64.getEncoder().encodeToString(imageBytes));

        Map<String, Object> inlineData = new HashMap<>();
        inlineData.put("inline_data", imageData);

        Map<String, Object> content = new HashMap<>();
        content.put("parts", new Object[]{textPart, inlineData});

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", new Object[]{content});

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", geminiApiKey);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        RestTemplate restTemplate = new RestTemplate();

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(geminiApiUrl, request, Map.class);
            Map<String, Object> body = response.getBody();
            if (body == null) return result;

            List<Map<String, Object>> candidates = (List<Map<String, Object>>) body.get("candidates");
            if (candidates == null || candidates.isEmpty()) return result;

            Map<String, Object> contentRes = (Map<String, Object>) candidates.get(0).get("content");
            if (contentRes == null) return result;

            List<Map<String, Object>> partsRes = (List<Map<String, Object>>) contentRes.get("parts");
            if (partsRes == null || partsRes.isEmpty()) return result;

            String text = (String) partsRes.get(0).get("text");
            if (text == null || text.trim().equalsIgnoreCase("NONE")) return result;

            // Parse comma-separated IDs and match with products
            String[] idStrings = text.replaceAll("[^0-9,]", "").split(",");
            for (String idStr : idStrings) {
                String trimmed = idStr.trim();
                if (!trimmed.isEmpty()) {
                    try {
                        int pid = Integer.parseInt(trimmed);
                        for (productAiEntity p : allProducts) {
                            if (p.getId() == pid) {
                                Map<String, Object> match = new HashMap<>();
                                match.put("productId", p.getId());
                                match.put("name", p.getName());
                                result.add(match);
                                break;
                            }
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    // =========================================================
    // Shared helper: Call Gemini with a text prompt
    // =========================================================
    private String callGeminiText(String prompt) {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            return "AI assistant is not configured. Please set GEMINI_API_KEY on the server.";
        }
        Map<String, Object> parts = new HashMap<>();
        parts.put("text", prompt);

        Map<String, Object> content = new HashMap<>();
        content.put("parts", new Object[]{parts});

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", new Object[]{content});

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", geminiApiKey);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        RestTemplate restTemplate = new RestTemplate();
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(geminiApiUrl, request, Map.class);
            Map<String, Object> body = response.getBody();
            if (body == null) return "Sorry, AI did not return a response.";

            List<Map<String, Object>> candidates = (List<Map<String, Object>>) body.get("candidates");
            if (candidates == null || candidates.isEmpty()) return "Sorry, AI could not generate a response.";

            Map<String, Object> contentRes = (Map<String, Object>) candidates.get(0).get("content");
            if (contentRes == null) return "Sorry, AI response is empty.";

            List<Map<String, Object>> partsRes = (List<Map<String, Object>>) contentRes.get("parts");
            if (partsRes == null || partsRes.isEmpty()) return "Sorry, AI response is empty.";

            Object text = partsRes.get(0).get("text");
            if (text == null) return "Sorry, AI response does not contain text.";
            return text.toString();

        } catch (Exception e) {
            e.printStackTrace();
            return "Sorry, AI system is under maintenance. Please try again later!";
        }
    }
}