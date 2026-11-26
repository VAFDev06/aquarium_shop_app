package com.example.BEDACS3.controller;

import com.example.BEDACS3.Config.FileStorageUtil;
import com.example.BEDACS3.Repository.entity.UserEntity;
import com.example.BEDACS3.Repository.impl.UserRepositoryImpl;
import com.example.BEDACS3.Service.model.address.AddressRequest;
import com.example.BEDACS3.Service.model.auth.ChangePasswordRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserRepositoryImpl userRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    // Get current user's profile
    @GetMapping("/profile")
    public ResponseEntity<?> getUserProfile() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        UserEntity user = userRepository.findByEmail(email);

        Map<String, Integer> orderCounts =
                userRepository.getOrderCounts(user.getId());

        Map<String, Object> profileData = new HashMap<>();

        profileData.put("id", user.getId());
        profileData.put("name", user.getName());
        profileData.put("email", user.getEmail());
        profileData.put("avatar", user.getAvatar());
        profileData.put("numberPhone", user.getNumberPhone());

        profileData.put("pendingCount",
                orderCounts.get("pendingCount"));

        profileData.put("shippingCount",
                orderCounts.get("shippingCount"));

        profileData.put("completedCount",
                orderCounts.get("completedCount"));

        return ResponseEntity.ok(profileData);
    }

    // Update user profile
    @PutMapping("/update-profile")
    public ResponseEntity<?> updateProfile(
            @RequestParam("name") String name,
            @RequestParam("phone") String phone,
            @RequestParam(value = "file", required = false) MultipartFile file) {

        try {
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            String email = authentication.getName();

            UserEntity currentUser =
                    userRepository.findByEmail(email);

            String fileName = currentUser.getAvatar();

            // Save new avatar safely if provided
            if (file != null && !file.isEmpty()) {
                fileName = FileStorageUtil.saveImage(file);
            }

            boolean isUpdated =
                    userRepository.updateUserInfo(
                            email,
                            name,
                            phone,
                            fileName
                    );

            Map<String, Object> response = new HashMap<>();

            if (isUpdated) {

                response.put("success", true);
                response.put(
                        "message",
                        "Profile updated successfully!"
                );

                return ResponseEntity.ok(response);

            } else {

                response.put("success", false);
                response.put(
                        "message",
                        "Failed to update database!"
                );

                return ResponseEntity
                        .badRequest()
                        .body(response);
            }

        } catch (IOException e) {

            Map<String, Object> response = new HashMap<>();

            response.put("success", false);
            response.put(
                    "message",
                    "Failed to save image file!"
            );

            return ResponseEntity
                    .status(500)
                    .body(response);
        }
    }

    // Get all addresses of the current user
    @GetMapping("/address/my-addresses")
    public ResponseEntity<?> getMyAddresses() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        UserEntity currentUser =
                userRepository.findByEmail(email);

        int userId = currentUser.getId();

        return ResponseEntity.ok(
                userRepository.getMyAddresses(userId)
        );
    }

    // Add a new delivery address (Hotel + Room)
    @PostMapping("/address/add")
    public ResponseEntity<?> addAddress(
            @RequestBody AddressRequest req) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        UserEntity currentUser =
                userRepository.findByEmail(email);

        int userId = currentUser.getId();

        boolean success =
                userRepository.insertAddress(
                        userId,
                        req.hotelId,
                        req.roomNumber,
                        req.guestName
                );

        Map<String, Object> response = new HashMap<>();

        response.put("success", success);

        response.put(
                "message",
                success
                        ? "Delivery address added successfully!"
                        : "Failed to add delivery address!"
        );

        return success
                ? ResponseEntity.ok(response)
                : ResponseEntity.badRequest().body(response);
    }

    // Update an existing delivery address
    @PutMapping("/address/update")
    public ResponseEntity<?> updateAddress(
            @RequestBody AddressRequest req) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        UserEntity currentUser =
                userRepository.findByEmail(email);

        int userId = currentUser.getId();

        boolean success =
                userRepository.updateAddress(
                        req.id,
                        userId,
                        req.hotelId,
                        req.roomNumber,
                        req.guestName
                );

        Map<String, Object> response = new HashMap<>();

        response.put("success", success);

        response.put(
                "message",
                success
                        ? "Address updated successfully!"
                        : "Address does not exist or you do not have permission to access it!"
        );

        return success
                ? ResponseEntity.ok(response)
                : ResponseEntity.badRequest().body(response);
    }

    // Delete a delivery address
    @DeleteMapping("/address/delete/{id}")
    public ResponseEntity<?> deleteAddress(
            @PathVariable int id) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        UserEntity currentUser =
                userRepository.findByEmail(email);

        int userId = currentUser.getId();

        boolean success =
                userRepository.deleteAddress(id, userId);

        return success
                ? ResponseEntity.ok(
                "Delivery address deleted successfully!"
        )
                : ResponseEntity.badRequest().body(
                "Unable to delete this delivery address!"
        );
    }

    // Get all linked hotels
    @GetMapping("/address/hotels")
    public ResponseEntity<?> getAllHotels() {
        return ResponseEntity.ok(
                userRepository.getAllHotels()
        );
    }

    // Change user password
    @PutMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @RequestBody ChangePasswordRequest request) {

        try {
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            String email = authentication.getName();

            UserEntity currentUser =
                    userRepository.findByEmail(email);

            if (currentUser == null) {
                return ResponseEntity
                        .badRequest()
                        .body("User not found!");
            }

            // Verify old password
            if (request.getOldPassword() == null || !passwordEncoder.matches(
                    request.getOldPassword(),
                    currentUser.getPassword())) {

                return ResponseEntity
                        .badRequest()
                        .body("Incorrect old password!");
            }

            if (request.getNewPassword() == null || request.getNewPassword().length() < 6) {
                return ResponseEntity
                        .badRequest()
                        .body("New password must be at least 6 characters!");
            }

            // Encrypt new password
            String hashedNewPassword =
                    passwordEncoder.encode(
                            request.getNewPassword()
                    );

            boolean isUpdated =
                    userRepository.updatePassword(
                            email,
                            hashedNewPassword
                    );

            if (isUpdated) {

                return ResponseEntity.ok(
                        "Password changed successfully!"
                );

            } else {

                return ResponseEntity
                        .badRequest()
                        .body("Failed to save new password!");
            }

        } catch (Exception e) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "Server error: " + e.getMessage()
                    );
        }
    }
}