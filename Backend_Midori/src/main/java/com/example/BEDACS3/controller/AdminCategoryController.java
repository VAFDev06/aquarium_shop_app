package com.example.BEDACS3.controller;

import com.example.BEDACS3.Database.DatabaseDA;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin/categories")
@CrossOrigin("*")
public class AdminCategoryController {

    // 1. GET /api/admin/categories (Fetch all categories with product count)
    @GetMapping
    public ResponseEntity<?> getAllCategories() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT c.id, c.name, c.description, c.created_at, c.updated_at, " +
                     "       COUNT(p.id) as product_count " +
                     "FROM categories c " +
                     "LEFT JOIN products p ON c.id = p.categoryId " +
                     "GROUP BY c.id, c.name, c.description, c.created_at, c.updated_at " +
                     "ORDER BY c.id ASC";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", rs.getInt("id"));
                map.put("name", rs.getString("name"));
                map.put("description", rs.getString("description"));
                map.put("productCount", rs.getInt("product_count"));
                Timestamp createdAt = rs.getTimestamp("created_at");
                map.put("createdAt", createdAt != null ? createdAt.toString() : null);
                Timestamp updatedAt = rs.getTimestamp("updated_at");
                map.put("updatedAt", updatedAt != null ? updatedAt.toString() : null);
                list.add(map);
            }
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Error: " + e.getMessage()));
        }
    }

    // 2. GET /api/admin/categories/{id}
    @GetMapping("/{id}")
    public ResponseEntity<?> getCategoryById(@PathVariable int id) {
        String sql = "SELECT c.id, c.name, c.description, c.created_at, c.updated_at, " +
                     "       COUNT(p.id) as product_count " +
                     "FROM categories c " +
                     "LEFT JOIN products p ON c.id = p.categoryId " +
                     "WHERE c.id = ? " +
                     "GROUP BY c.id, c.name, c.description, c.created_at, c.updated_at";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("id", rs.getInt("id"));
                    map.put("name", rs.getString("name"));
                    map.put("description", rs.getString("description"));
                    map.put("productCount", rs.getInt("product_count"));
                    Timestamp createdAt = rs.getTimestamp("created_at");
                    map.put("createdAt", createdAt != null ? createdAt.toString() : null);
                    Timestamp updatedAt = rs.getTimestamp("updated_at");
                    map.put("updatedAt", updatedAt != null ? updatedAt.toString() : null);
                    return ResponseEntity.ok(map);
                }
            }
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Category not found"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Error: " + e.getMessage()));
        }
    }

    // 3. POST /api/admin/categories (Create new category)
    @PostMapping
    public ResponseEntity<?> createCategory(@RequestBody Map<String, Object> request) {
        String name = (String) request.get("name");
        String description = (String) request.get("description");

        if (name == null || name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Category name is required"));
        }

        String sql = "INSERT INTO categories (name, description, created_at) VALUES (?, ?, NOW())";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name.trim());
            ps.setString(2, description != null ? description.trim() : "");
            ps.executeUpdate();

            int newId = 0;
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    newId = rs.getInt(1);
                }
            }

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("success", true);
            response.put("id", newId);
            response.put("name", name.trim());
            response.put("description", description != null ? description.trim() : "");
            response.put("productCount", 0);
            response.put("message", "Category created successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Error: " + e.getMessage()));
        }
    }

    // 4. PUT /api/admin/categories/{id} (Update category)
    @PutMapping("/{id}")
    public ResponseEntity<?> updateCategory(@PathVariable int id, @RequestBody Map<String, Object> request) {
        String name = (String) request.get("name");
        String description = (String) request.get("description");

        if (name == null || name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Category name is required"));
        }

        String sql = "UPDATE categories SET name = ?, description = ?, updated_at = NOW() WHERE id = ?";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name.trim());
            ps.setString(2, description != null ? description.trim() : "");
            ps.setInt(3, id);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                Map<String, Object> response = new LinkedHashMap<>();
                response.put("success", true);
                response.put("id", id);
                response.put("name", name.trim());
                response.put("description", description != null ? description.trim() : "");
                response.put("message", "Category updated successfully");
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(404).body(Map.of("success", false, "message", "Category not found"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Error: " + e.getMessage()));
        }
    }

    // 5. DELETE /api/admin/categories/{id} (Safe deletion with FK check)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCategory(@PathVariable int id) {
        // Step 1: Check if any products reference this category
        String countSql = "SELECT COUNT(*) FROM products WHERE categoryId = ?";
        try (Connection conn = DatabaseDA.getConnection()) {
            int productCount = 0;
            try (PreparedStatement psCount = conn.prepareStatement(countSql)) {
                psCount.setInt(1, id);
                try (ResultSet rs = psCount.executeQuery()) {
                    if (rs.next()) {
                        productCount = rs.getInt(1);
                    }
                }
            }

            if (productCount > 0) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Cannot delete category: It is currently assigned to " + productCount + " product(s). Please reassign or delete these products first."
                ));
            }

            // Step 2: Delete category safely
            String deleteSql = "DELETE FROM categories WHERE id = ?";
            try (PreparedStatement psDelete = conn.prepareStatement(deleteSql)) {
                psDelete.setInt(1, id);
                int affected = psDelete.executeUpdate();
                if (affected > 0) {
                    return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", "Category deleted successfully"
                    ));
                } else {
                    return ResponseEntity.status(404).body(Map.of(
                        "success", false,
                        "message", "Category not found"
                    ));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }
}
