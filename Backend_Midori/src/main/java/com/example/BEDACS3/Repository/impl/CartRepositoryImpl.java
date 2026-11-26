package com.example.BEDACS3.Repository.impl;

import com.example.BEDACS3.Database.DatabaseDA;
import com.example.BEDACS3.Repository.CartRepository;

import com.example.BEDACS3.Service.model.cart.CartItemDTO;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class CartRepositoryImpl implements CartRepository {

    @Override
    public void addToCart(int userId, int productId, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        try (Connection conn = DatabaseDA.getConnection()) {
            // Check product stock
            String stockSql = "SELECT name, quantity FROM products WHERE id = ?";
            int currentStock = 0;
            String prodName = "";
            try (PreparedStatement psStock = conn.prepareStatement(stockSql)) {
                psStock.setInt(1, productId);
                try (ResultSet rs = psStock.executeQuery()) {
                    if (rs.next()) {
                        prodName = rs.getString("name");
                        currentStock = rs.getInt("quantity");
                    } else {
                        throw new IllegalArgumentException("Product not found");
                    }
                }
            }

            // Check current cart quantity
            int existingCartId = -1;
            int existingCartQty = 0;
            String cartSql = "SELECT id, quantity FROM cart WHERE userId = ? AND productId = ?";
            try (PreparedStatement psCart = conn.prepareStatement(cartSql)) {
                psCart.setInt(1, userId);
                psCart.setInt(2, productId);
                try (ResultSet rs = psCart.executeQuery()) {
                    if (rs.next()) {
                        existingCartId = rs.getInt("id");
                        existingCartQty = rs.getInt("quantity");
                    }
                }
            }

            if (existingCartQty + quantity > currentStock) {
                throw new IllegalStateException("Only " + currentStock + " items are available in stock.");
            }

            if (existingCartId != -1) {
                String sql = "UPDATE cart SET quantity = quantity + ? WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, quantity);
                    ps.setInt(2, existingCartId);
                    ps.executeUpdate();
                }
            } else {
                String sql = "INSERT INTO cart (userId, productId, quantity) VALUES (?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, userId);
                    ps.setInt(2, productId);
                    ps.setInt(3, quantity);
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Database error: " + e.getMessage());
        }
    }


    @Override
    public List<CartItemDTO> getMyCart(int userId) {
        List<CartItemDTO> list = new ArrayList<>();
        // JOIN bảng cart với products và product_images để lấy đầy đủ thông tin cho Android
        String sql = "SELECT c.id as cartId, c.quantity, p.id as productId, p.name, p.price, " +
                "       (SELECT image_path FROM product_images WHERE product_id = p.id LIMIT 1) as image_path " +
                "FROM cart c " +
                "JOIN products p ON c.productId = p.id " +
                "WHERE c.userId = ?";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                CartItemDTO item = new CartItemDTO();
                item.setCartId(rs.getInt("cartId"));
                item.setProductId(rs.getInt("productId"));
                item.setProductName(rs.getString("name"));
                item.setPrice(rs.getDouble("price"));
                item.setQuantity(rs.getInt("quantity"));
                item.setProductImage(rs.getString("image_path"));
                list.add(item);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
    @Override
    public void removeCartItem(int cartId, int userId) {
        String sql = "DELETE FROM cart WHERE id = ? AND userId = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cartId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}