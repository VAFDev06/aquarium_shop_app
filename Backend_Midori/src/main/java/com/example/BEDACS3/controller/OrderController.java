package com.example.BEDACS3.controller;

import com.example.BEDACS3.Repository.OrderRepository;
import com.example.BEDACS3.Repository.impl.NotificationRepositoryImpl;
import com.example.BEDACS3.Repository.impl.UserRepositoryImpl;
import com.example.BEDACS3.Repository.impl.reviewRepositoryImpl;
import com.example.BEDACS3.Service.model.order.OrderDTO;
import com.example.BEDACS3.Service.model.order.OrderItemDTO;
import com.example.BEDACS3.Service.model.order.OrderRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final Set<String> redeemedZaloPayTransIds = ConcurrentHashMap.newKeySet();

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepositoryImpl userRepository;

    @Autowired
    private NotificationRepositoryImpl notificationRepository;

    @Autowired
    private reviewRepositoryImpl reviewRepo;

    // Get the current user's orders by status
    @GetMapping("/my-orders")
    public ResponseEntity<?> getMyOrders(@RequestParam("status") int status) {
        try {
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            String email = authentication.getName();

            List<OrderDTO> orders =
                    orderRepository.findOrdersByUserAndStatus(email, status);

            return ResponseEntity.ok(orders);

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body("Error loading orders: " + e.getMessage());
        }
    }

    // Get order item details
    @GetMapping("/order-items")
    public ResponseEntity<?> getOrderItems(
            @RequestParam("orderId") int orderId) {

        try {
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            String email = authentication.getName();

            var currentUser = userRepository.findByEmail(email);
            int userId = currentUser.getId();

            // Ownership check: only the order owner, ADMIN (1), or STAFF (2) can view order items
            OrderDTO orderDetail = orderRepository.findOrderDetailById(orderId);
            if (orderDetail == null) {
                return ResponseEntity.notFound().build();
            }
            if (orderDetail.getUserId() != userId && currentUser.getRoleid() != 1 && currentUser.getRoleid() != 2) {
                return ResponseEntity.status(403).body("Forbidden: You do not have permission to view this order.");
            }

            List<OrderItemDTO> items =
                    orderRepository.findOrderItemsByOrderId(orderId);

            for (OrderItemDTO item : items) {

                boolean reviewed =
                        reviewRepo.hasReviewed(
                                userId,
                                item.getProductId(),
                                orderId
                        );

                item.setReviewed(reviewed);
            }

            return ResponseEntity.ok(items);

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body("Error loading order details: " + e.getMessage());
        }
    }

    // =========================================================
    // 1. CASH ON DELIVERY (COD)
    // =========================================================
    @PostMapping("/create")
    public ResponseEntity<?> createOrder(
            @RequestBody OrderRequest request) {

        try {
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            String email = authentication.getName();

            int userId = userRepository.findByEmail(email).getId();

            boolean success = orderRepository.placeOrder(
                    userId,
                    request.getAddressId(),
                    request.getTotalAmount(),
                    request.getPaymentMethod(),
                    request.getItems()
            );

            if (success) {

                String title = "Order placed successfully 🛎️";

                String message;
                if ("VISA".equalsIgnoreCase(request.getPaymentMethod())) {
                    message = "Your VISA order worth "
                            + String.format("%,.0f", request.getTotalAmount())
                            + " VND has been paid successfully. Our staff will bring it to your room shortly!";
                } else {
                    message = "Your COD order worth "
                            + String.format("%,.0f", request.getTotalAmount())
                            + " VND has been received. Our staff will bring it to your room shortly!";
                }

                notificationRepository.insertNotification(
                        userId,
                        title,
                        message
                );

                return ResponseEntity.ok(
                        "Order placed successfully!"
                );

            } else {

                return ResponseEntity.badRequest()
                        .body("System error while placing the order");
            }

        } catch (Exception e) {

            return ResponseEntity.badRequest()
                    .body("Error: " + e.getMessage());
        }
    }

    // =========================================================
    // 2. CREATE ZALOPAY PAYMENT LINK
    // =========================================================
    @PostMapping("/create-zalopay")
    public ResponseEntity<?> createZaloPayOrder(
            @RequestBody OrderRequest request) {

        try {
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            String email = authentication.getName();

            int userId = userRepository.findByEmail(email).getId();

            String app_trans_id =
                    new java.text.SimpleDateFormat("yyMMdd")
                            .format(new java.util.Date())
                            + "_"
                            + System.currentTimeMillis();

            Map<String, Object> order = new HashMap<>();

            order.put(
                    "app_id",
                    com.example.BEDACS3.Config.ZaloPayConfig.APP_ID
            );

            order.put(
                    "app_trans_id",
                    app_trans_id
            );

            order.put(
                    "app_time",
                    System.currentTimeMillis()
            );

            order.put(
                    "app_user",
                    "User_" + userId
            );

            order.put(
                    "amount",
                    (long) request.getTotalAmount()
            );

            order.put(
                    "description",
                    "Payment for order #" + app_trans_id
            );

            order.put(
                    "bank_code",
                    ""
            );

            order.put(
                    "item",
                    "[]"
            );

            order.put(
                    "embed_data",
                    "{}"
            );

            order.put(
                    "callback_url",
                    com.example.BEDACS3.Config.ZaloPayConfig.CALLBACK_URL
            );

            String data =
                    order.get("app_id")
                            + "|"
                            + order.get("app_trans_id")
                            + "|"
                            + order.get("app_user")
                            + "|"
                            + order.get("amount")
                            + "|"
                            + order.get("app_time")
                            + "|"
                            + order.get("embed_data")
                            + "|"
                            + order.get("item");

            String mac =
                    com.example.BEDACS3.Config.HMACUtil
                            .HMacHexStringEncode(
                                    "HmacSHA256",
                                    com.example.BEDACS3.Config.ZaloPayConfig.KEY1,
                                    data
                            );

            order.put("mac", mac);

            org.springframework.http.HttpHeaders headers =
                    new org.springframework.http.HttpHeaders();

            headers.setContentType(
                    org.springframework.http.MediaType
                            .APPLICATION_FORM_URLENCODED
            );

            StringBuilder postData =
                    new StringBuilder();

            for (Map.Entry<String, Object> param : order.entrySet()) {

                if (postData.length() != 0) {
                    postData.append('&');
                }

                postData.append(
                        java.net.URLEncoder.encode(
                                param.getKey(),
                                "UTF-8"
                        )
                );

                postData.append('=');

                postData.append(
                        java.net.URLEncoder.encode(
                                String.valueOf(param.getValue()),
                                "UTF-8"
                        )
                );
            }

            org.springframework.http.HttpEntity<String> entity =
                    new org.springframework.http.HttpEntity<>(
                            postData.toString(),
                            headers
                    );

            org.springframework.web.client.RestTemplate restTemplate =
                    new org.springframework.web.client.RestTemplate();

            ResponseEntity<String> response =
                    restTemplate.postForEntity(
                            com.example.BEDACS3.Config.ZaloPayConfig
                                    .CREATE_ORDER_URL,
                            entity,
                            String.class
                    );

            ObjectMapper mapper = new ObjectMapper();

            Map<String, Object> responseMap =
                    mapper.readValue(
                            response.getBody(),
                            Map.class
                    );

            responseMap.put(
                    "app_trans_id",
                    app_trans_id
            );

            return ResponseEntity.ok(responseMap);

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.badRequest()
                    .body("ZaloPay error: " + e.getMessage());
        }
    }

    // =========================================================
    // 3. CHECK ZALOPAY PAYMENT STATUS - SAVE ORDER & NOTIFY USER
    // =========================================================
    @PostMapping("/check-zalopay")
    public ResponseEntity<?> checkZaloPayStatus(
            @RequestParam("app_trans_id") String appTransId,
            @RequestBody OrderRequest request) {

        try {
            if (appTransId == null || appTransId.isBlank()) {
                return ResponseEntity.badRequest().body("Missing app_trans_id");
            }
            if (redeemedZaloPayTransIds.contains(appTransId)) {
                return ResponseEntity.badRequest().body("This ZaloPay transaction has already been processed.");
            }

            String appId =
                    com.example.BEDACS3.Config.ZaloPayConfig.APP_ID;

            String key1 =
                    com.example.BEDACS3.Config.ZaloPayConfig.KEY1;

            String data =
                    appId + "|" + appTransId + "|" + key1;

            String mac =
                    com.example.BEDACS3.Config.HMACUtil
                            .HMacHexStringEncode(
                                    "HmacSHA256",
                                    key1,
                                    data
                            );

            org.springframework.http.HttpHeaders headers =
                    new org.springframework.http.HttpHeaders();

            headers.setContentType(
                    org.springframework.http.MediaType
                            .APPLICATION_FORM_URLENCODED
            );

            String postData =
                    "app_id="
                            + URLEncoder.encode(appId, StandardCharsets.UTF_8)
                            + "&app_trans_id="
                            + URLEncoder.encode(appTransId, StandardCharsets.UTF_8)
                            + "&mac="
                            + URLEncoder.encode(mac, StandardCharsets.UTF_8);

            org.springframework.http.HttpEntity<String> entity =
                    new org.springframework.http.HttpEntity<>(
                            postData,
                            headers
                    );

            org.springframework.web.client.RestTemplate restTemplate =
                    new org.springframework.web.client.RestTemplate();

            ResponseEntity<String> response =
                    restTemplate.postForEntity(
                            com.example.BEDACS3.Config.ZaloPayConfig.QUERY_ORDER_URL,
                            entity,
                            String.class
                    );

            ObjectMapper mapper = new ObjectMapper();

            JsonNode jsonResult =
                    mapper.readTree(response.getBody());

            int returnCode =
                    jsonResult.get("return_code").asInt();

            if (returnCode == 1) {
                if (!redeemedZaloPayTransIds.add(appTransId)) {
                    return ResponseEntity.badRequest().body("This ZaloPay transaction has already been processed.");
                }

                Authentication authentication =
                        SecurityContextHolder
                                .getContext()
                                .getAuthentication();

                String email = authentication.getName();

                int userId =
                        userRepository.findByEmail(email).getId();

                boolean success =
                        orderRepository.placeOrder(
                                userId,
                                request.getAddressId(),
                                request.getTotalAmount(),
                                "ZaloPay",
                                request.getItems()
                        );

                if (success) {

                    String title =
                            "ZaloPay payment successful 💸";

                    String message =
                            "Your order worth "
                                    + String.format(
                                    "%,.0f",
                                    request.getTotalAmount()
                            )
                                    + " VND has been successfully paid. "
                                    + "Our staff will bring it to your room shortly!";

                    notificationRepository.insertNotification(
                            userId,
                            title,
                            message
                    );
                }

                return ResponseEntity.ok(
                        "Payment successful!"
                );

            } else {

                String returnMsg =
                        jsonResult.has("return_message")
                                ? jsonResult
                                .get("return_message")
                                .asText()
                                : "Unknown error";

                return ResponseEntity.badRequest()
                        .body("ZaloPay: " + returnMsg);
            }

        } catch (Exception e) {

            return ResponseEntity.badRequest()
                    .body("System error while checking ZaloPay payment");
        }
    }
}