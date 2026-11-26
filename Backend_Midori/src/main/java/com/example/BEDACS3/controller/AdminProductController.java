package com.example.BEDACS3.controller;

import com.example.BEDACS3.Config.FileStorageUtil;
import com.example.BEDACS3.Database.DatabaseDA;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.sql.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin/products")
@CrossOrigin("*")
public class AdminProductController {

    private boolean checkHasStatusColumn(Connection conn) {
        try {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getColumns(null, null, "products", "status")) {
                if (rs.next()) return true;
            }
            try (ResultSet rs = meta.getColumns(null, null, "PRODUCTS", "STATUS")) {
                if (rs.next()) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    // Ensure status column exists in products table on startup/first call
    private synchronized void ensureProductStatusColumn() {
        try (Connection conn = DatabaseDA.getConnection()) {
            if (!checkHasStatusColumn(conn)) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("ALTER TABLE products ADD COLUMN status TINYINT DEFAULT 1");
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
    }

    // 1. GET /api/admin/products
    @GetMapping
    public ResponseEntity<?> getAllProducts() {
        ensureProductStatusColumn();
        List<Map<String, Object>> list = new ArrayList<>();

        try (Connection conn = DatabaseDA.getConnection()) {
            boolean hasStatus = checkHasStatusColumn(conn);

            // Fetch all product images mapped by product_id
            Map<Integer, List<String>> productImagesMap = new LinkedHashMap<>();
            String sqlImages = "SELECT product_id, image_path FROM product_images ORDER BY id ASC";
            try (PreparedStatement psImages = conn.prepareStatement(sqlImages);
                 ResultSet rsImages = psImages.executeQuery()) {
                while (rsImages.next()) {
                    int pId = rsImages.getInt("product_id");
                    String imgPath = rsImages.getString("image_path");
                    productImagesMap.computeIfAbsent(pId, k -> new ArrayList<>()).add(imgPath);
                }
            } catch (Exception ignored) {}

            String statusSelect = hasStatus ? "COALESCE(p.status, 1) as status" : "1 as status";
            String sql = "SELECT p.id, p.name, p.description, p.price, p.quantity, p.categoryId, " +
                    "       " + statusSelect + ", p.created_at, p.updated_at, " +
                    "       c.name as categoryName " +
                    "FROM products p " +
                    "LEFT JOIN categories c ON p.categoryId = c.id " +
                    "ORDER BY p.id DESC";

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", id);
                    map.put("name", rs.getString("name"));
                    map.put("description", rs.getString("description"));
                    map.put("price", rs.getDouble("price"));
                    map.put("quantity", rs.getInt("quantity"));
                    map.put("categoryId", rs.getObject("categoryId"));
                    map.put("categoryName", rs.getString("categoryName"));
                    map.put("status", rs.getInt("status"));

                    List<String> images = productImagesMap.getOrDefault(id, new ArrayList<>());
                    map.put("images", images);
                    map.put("image", !images.isEmpty() ? images.get(0) : null);

                    Timestamp createdAt = rs.getTimestamp("created_at");
                    map.put("createdAt", createdAt != null ? createdAt.toString() : null);
                    list.add(map);
                }
            }
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    // 2. GET /api/admin/products/categories
    @GetMapping("/categories")
    public ResponseEntity<?> getCategories() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT id, name FROM categories ORDER BY id ASC";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", rs.getInt("id"));
                map.put("name", rs.getString("name"));
                list.add(map);
            }
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    // 3. POST /api/admin/products (Create Product with up to 4 images)
    @PostMapping(consumes = {"multipart/form-data", "application/json", "application/x-www-form-urlencoded"})
    public ResponseEntity<?> createProduct(
            @RequestParam("name") String name,
            @RequestParam("price") double price,
            @RequestParam(value = "quantity", required = false) Integer quantity,
            @RequestParam(value = "stock", required = false) Integer stock,
            @RequestParam(value = "categoryId", required = false) Integer categoryId,
            @RequestParam(value = "description", required = false, defaultValue = "") String description,
            @RequestParam(value = "status", required = false, defaultValue = "1") int status,
            @RequestParam(value = "images", required = false) List<MultipartFile> imageFiles,
            @RequestParam(value = "image", required = false) MultipartFile singleImageFile,
            @RequestParam(value = "imageUrls", required = false) List<String> imageUrls,
            @RequestParam(value = "imageUrl", required = false) String singleImageUrl) {

        ensureProductStatusColumn();
        if (name == null || name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Product name is required"));
        }
        if (price < 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Price must be >= 0"));
        }
        int finalQuantity = quantity != null ? quantity : (stock != null ? stock : 0);
        if (finalQuantity < 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Quantity/stock must be >= 0"));
        }

        try (Connection conn = DatabaseDA.getConnection()) {
            boolean hasStatus = checkHasStatusColumn(conn);
            String sql;
            if (hasStatus) {
                sql = "INSERT INTO products (name, description, price, quantity, categoryId, status, created_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, NOW())";
            } else {
                sql = "INSERT INTO products (name, description, price, quantity, categoryId, created_at) " +
                        "VALUES (?, ?, ?, ?, ?, NOW())";
            }

            int newId = 0;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name.trim());
                ps.setString(2, description != null ? description : "");
                ps.setDouble(3, price);
                ps.setInt(4, finalQuantity);
                if (categoryId != null && categoryId > 0) {
                    ps.setInt(5, categoryId);
                } else {
                    ps.setNull(5, Types.INTEGER);
                }
                if (hasStatus) {
                    ps.setInt(6, status);
                }
                ps.executeUpdate();

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        newId = rs.getInt(1);
                    }
                }
            }

            // Collect all images (up to 4)
            List<String> savedPaths = new ArrayList<>();

            // 1. Files
            if (imageFiles != null) {
                for (MultipartFile f : imageFiles) {
                    if (f != null && !f.isEmpty() && savedPaths.size() < 4) {
                        savedPaths.add(saveFile(f));
                    }
                }
            }
            if (singleImageFile != null && !singleImageFile.isEmpty() && savedPaths.size() < 4) {
                savedPaths.add(saveFile(singleImageFile));
            }

            // 2. URLs
            if (imageUrls != null) {
                for (String url : imageUrls) {
                    if (url != null && !url.isBlank() && savedPaths.size() < 4) {
                        savedPaths.add(url.trim());
                    }
                }
            }
            if (singleImageUrl != null && !singleImageUrl.isBlank() && savedPaths.size() < 4) {
                savedPaths.add(singleImageUrl.trim());
            }

            // Save images into product_images
            if (newId > 0 && !savedPaths.isEmpty()) {
                String sqlImg = "INSERT INTO product_images (product_id, image_path) VALUES (?, ?)";
                try (PreparedStatement psImg = conn.prepareStatement(sqlImg)) {
                    for (String path : savedPaths) {
                        psImg.setInt(1, newId);
                        psImg.setString(2, path);
                        psImg.addBatch();
                    }
                    psImg.executeBatch();
                }
            }

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", true);
            resp.put("id", newId);
            resp.put("productId", newId);
            resp.put("name", name.trim());
            resp.put("description", description != null ? description : "");
            resp.put("price", price);
            resp.put("quantity", finalQuantity);
            resp.put("categoryId", categoryId);
            resp.put("status", status);
            resp.put("message", "Product created successfully");
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // 4. PUT /api/admin/products/{id} (Update Product with up to 4 images)
    @PutMapping(value = "/{id}", consumes = {"multipart/form-data", "application/json", "application/x-www-form-urlencoded"})
    public ResponseEntity<?> updateProduct(
            @PathVariable int id,
            @RequestParam("name") String name,
            @RequestParam("price") double price,
            @RequestParam(value = "quantity", required = false) Integer quantity,
            @RequestParam(value = "stock", required = false) Integer stock,
            @RequestParam(value = "categoryId", required = false) Integer categoryId,
            @RequestParam(value = "description", required = false, defaultValue = "") String description,
            @RequestParam(value = "status", required = false, defaultValue = "1") int status,
            @RequestParam(value = "images", required = false) List<MultipartFile> imageFiles,
            @RequestParam(value = "image", required = false) MultipartFile singleImageFile,
            @RequestParam(value = "imageUrls", required = false) List<String> imageUrls,
            @RequestParam(value = "imageUrl", required = false) String singleImageUrl) {

        ensureProductStatusColumn();
        if (name == null || name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Product name is required"));
        }
        if (price < 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Price must be >= 0"));
        }
        int finalQuantity = quantity != null ? quantity : (stock != null ? stock : 0);
        if (finalQuantity < 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Quantity/stock must be >= 0"));
        }

        try (Connection conn = DatabaseDA.getConnection()) {
            boolean hasStatus = checkHasStatusColumn(conn);
            String sql;
            if (hasStatus) {
                sql = "UPDATE products SET name = ?, description = ?, price = ?, quantity = ?, categoryId = ?, status = ?, updated_at = NOW() WHERE id = ?";
            } else {
                sql = "UPDATE products SET name = ?, description = ?, price = ?, quantity = ?, categoryId = ?, updated_at = NOW() WHERE id = ?";
            }

            int rows;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, name.trim());
                ps.setString(2, description != null ? description : "");
                ps.setDouble(3, price);
                ps.setInt(4, finalQuantity);
                if (categoryId != null && categoryId > 0) {
                    ps.setInt(5, categoryId);
                } else {
                    ps.setNull(5, Types.INTEGER);
                }
                if (hasStatus) {
                    ps.setInt(6, status);
                    ps.setInt(7, id);
                } else {
                    ps.setInt(6, id);
                }
                rows = ps.executeUpdate();
            }

            if (rows > 0) {
                // Collect any new images provided
                List<String> newPaths = new ArrayList<>();
                if (imageFiles != null) {
                    for (MultipartFile f : imageFiles) {
                        if (f != null && !f.isEmpty() && newPaths.size() < 4) {
                            newPaths.add(saveFile(f));
                        }
                    }
                }
                if (singleImageFile != null && !singleImageFile.isEmpty() && newPaths.size() < 4) {
                    newPaths.add(saveFile(singleImageFile));
                }
                if (imageUrls != null) {
                    for (String url : imageUrls) {
                        if (url != null && !url.isBlank() && newPaths.size() < 4) {
                            newPaths.add(url.trim());
                        }
                    }
                }
                if (singleImageUrl != null && !singleImageUrl.isBlank() && newPaths.size() < 4) {
                    newPaths.add(singleImageUrl.trim());
                }

                // If new images were provided, replace the product images
                if (!newPaths.isEmpty()) {
                    try (PreparedStatement psDel = conn.prepareStatement("DELETE FROM product_images WHERE product_id = ?")) {
                        psDel.setInt(1, id);
                        psDel.executeUpdate();
                    }
                    try (PreparedStatement psIns = conn.prepareStatement("INSERT INTO product_images (product_id, image_path) VALUES (?, ?)")) {
                        for (String path : newPaths) {
                            psIns.setInt(1, id);
                            psIns.setString(2, path);
                            psIns.addBatch();
                        }
                        psIns.executeBatch();
                    }
                }

                Map<String, Object> resp = new HashMap<>();
                resp.put("success", true);
                resp.put("id", id);
                resp.put("name", name.trim());
                resp.put("description", description != null ? description : "");
                resp.put("price", price);
                resp.put("quantity", finalQuantity);
                resp.put("categoryId", categoryId);
                resp.put("status", status);
                resp.put("message", "Product updated successfully");
                return ResponseEntity.ok(resp);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // 5. DELETE /api/admin/products/{id}
    // Check if referenced in orderdetails; if so, deactivate (status = 0), otherwise delete permanently.
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProduct(@PathVariable int id) {
        ensureProductStatusColumn();
        try (Connection conn = DatabaseDA.getConnection()) {
            boolean hasStatus = checkHasStatusColumn(conn);
            // Check if product is in orderdetails
            String checkOrdersSql = "SELECT COUNT(*) FROM orderdetails WHERE productId = ?";
            try (PreparedStatement psCheck = conn.prepareStatement(checkOrdersSql)) {
                psCheck.setInt(1, id);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        // Product is in orderdetails -> DEACTIVATE to preserve order history
                        if (hasStatus) {
                            String deactSql = "UPDATE products SET status = 0, quantity = 0, updated_at = NOW() WHERE id = ?";
                            try (PreparedStatement psDeact = conn.prepareStatement(deactSql)) {
                                psDeact.setInt(1, id);
                                psDeact.executeUpdate();
                            }
                        } else {
                            String deactSql = "UPDATE products SET quantity = 0, updated_at = NOW() WHERE id = ?";
                            try (PreparedStatement psDeact = conn.prepareStatement(deactSql)) {
                                psDeact.setInt(1, id);
                                psDeact.executeUpdate();
                            }
                        }
                        return ResponseEntity.ok(Map.of(
                                "success", true,
                                "deactivated", true,
                                "message", "Product is used in orders. It has been deactivated instead of deleted."
                        ));
                    }
                }
            }

            // Not in any orders: can safely hard delete
            try (PreparedStatement psDelImg = conn.prepareStatement("DELETE FROM product_images WHERE product_id = ?")) {
                psDelImg.setInt(1, id);
                psDelImg.executeUpdate();
            }
            try (PreparedStatement psDelProd = conn.prepareStatement("DELETE FROM products WHERE id = ?")) {
                psDelProd.setInt(1, id);
                int affected = psDelProd.executeUpdate();
                if (affected > 0) {
                    return ResponseEntity.ok(Map.of("success", true, "message", "Product permanently deleted."));
                } else {
                    return ResponseEntity.notFound().build();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    private String saveFile(MultipartFile file) throws IOException {
        return FileStorageUtil.saveImage(file);
    }
}
