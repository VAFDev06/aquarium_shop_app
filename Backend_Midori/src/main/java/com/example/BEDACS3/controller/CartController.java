package com.example.BEDACS3.controller;

import com.example.BEDACS3.Repository.CartRepository;
import com.example.BEDACS3.Repository.UserRepository;
import com.example.BEDACS3.Service.model.cart.CartItemDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/cart", "/cart"})
public class CartController {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private UserRepository userRepository;

    // Get the current user ID from the JWT security token
    private int getCurrentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        return userRepository.findByEmail(email).getId();
    }

    // API to add a product to the cart
    @PostMapping("/add")
    public ResponseEntity<?> addToCart(
            @RequestParam("productId") int productId,
            @RequestParam("quantity") int quantity) {

        try {

            int userId = getCurrentUserId();

            cartRepository.addToCart(
                    userId,
                    productId,
                    quantity
            );

            return ResponseEntity.ok(
                    "Product added to cart successfully!"
            );

        } catch (Exception e) {

            return ResponseEntity
                    .badRequest()
                    .body("Error: " + e.getMessage());
        }
    }

    // API to get the current user's cart
    @GetMapping("/my-cart")
    public ResponseEntity<?> getMyCart() {

        try {

            int userId = getCurrentUserId();

            List<CartItemDTO> cart =
                    cartRepository.getMyCart(userId);

            return ResponseEntity.ok(cart);

        } catch (Exception e) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "Error loading cart: "
                                    + e.getMessage()
                    );
        }
    }

    // API to remove a product from the cart
    @DeleteMapping("/remove/{cartId}")
    public ResponseEntity<?> removeCartItem(
            @PathVariable int cartId) {

        try {
            int userId = getCurrentUserId();
            cartRepository.removeCartItem(cartId, userId);

            return ResponseEntity.ok(
                    "Product removed from cart successfully!"
            );

        } catch (Exception e) {

            return ResponseEntity
                    .badRequest()
                    .body("Error removing product from cart");
        }
    }

    // API to update cart item quantity
    @PutMapping("/update")
    public ResponseEntity<?> updateCartQuantity(
            @RequestParam("cartId") int cartId,
            @RequestParam("quantity") int quantity) {

        try {
            int userId = getCurrentUserId();
            boolean success =
                    userRepository.updateCartQuantity(
                            cartId,
                            userId,
                            quantity
                    );

            if (success) {
                return ResponseEntity.ok(
                        "Cart updated successfully"
                );
            } else {
                return ResponseEntity
                        .badRequest()
                        .body("Error updating cart quantity");
            }
        } catch (Exception e) {
            return ResponseEntity
                    .badRequest()
                    .body("Error: " + e.getMessage());
        }
    }
}