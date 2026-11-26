package com.example.BEDACS3.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payment")
@CrossOrigin("*")
public class PaymentController {

    /**
     * POST /api/payment/visa
     * Simulates VISA payment gateway processing.
     * Validates payment request and returns transaction result.
     */
    @PostMapping("/visa")
    public ResponseEntity<?> processVisaPayment(@RequestBody Map<String, Object> request) {
        try {
            double amount = 0.0;
            if (request.containsKey("amount") && request.get("amount") instanceof Number) {
                amount = ((Number) request.get("amount")).doubleValue();
            }

            if (amount <= 0) {
                Map<String, Object> failure = new HashMap<>();
                failure.put("success", false);
                failure.put("message", "Invalid payment amount.");
                return ResponseEntity.badRequest().body(failure);
            }

            // Optional test simulation: if cardNumber starts with "4000000000000000" or has failure flag
            if (request.containsKey("simulateFail") && Boolean.TRUE.equals(request.get("simulateFail"))) {
                Map<String, Object> failure = new HashMap<>();
                failure.put("success", false);
                failure.put("message", "Payment declined by issuing bank. Please check your card.");
                return ResponseEntity.ok(failure);
            }

            String transactionId = "VISA_" + System.currentTimeMillis();
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("transactionId", transactionId);
            response.put("paymentMethod", "VISA");
            response.put("amount", amount);
            response.put("message", "Visa payment authorized successfully.");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Visa gateway error: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
}
