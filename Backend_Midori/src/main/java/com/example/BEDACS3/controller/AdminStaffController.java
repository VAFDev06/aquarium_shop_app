package com.example.BEDACS3.controller;

import com.example.BEDACS3.Database.DatabaseDA;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.sql.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin/staff")
@CrossOrigin("*")
public class AdminStaffController {

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    // GET /api/admin/staff
    @GetMapping
    public ResponseEntity<?> getAllStaff() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT u.id, u.name, u.username, u.email, u.numberPhone, u.status, u.roleid, u.create_at, u.avatar " +
                     "FROM users u WHERE u.roleid = 2 ORDER BY u.id DESC";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", rs.getInt("id"));
                map.put("name", rs.getString("name"));
                map.put("username", rs.getString("username"));
                map.put("email", rs.getString("email"));
                map.put("numberPhone", rs.getString("numberPhone"));
                map.put("status", rs.getInt("status"));
                map.put("roleid", rs.getInt("roleid"));
                map.put("roleName", "staff");
                map.put("createdAt", rs.getTimestamp("create_at") != null ? rs.getTimestamp("create_at").toString() : null);
                map.put("avatar", rs.getString("avatar"));
                list.add(map);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ResponseEntity.ok(list);
    }

    // GET /api/admin/staff/{id}
    @GetMapping("/{id}")
    public ResponseEntity<?> getStaffById(@PathVariable int id) {
        String sql = "SELECT u.id, u.name, u.username, u.email, u.numberPhone, u.status, u.roleid, u.create_at, u.avatar " +
                     "FROM users u WHERE u.id = ? AND u.roleid = 2";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", rs.getInt("id"));
                    map.put("name", rs.getString("name"));
                    map.put("username", rs.getString("username"));
                    map.put("email", rs.getString("email"));
                    map.put("numberPhone", rs.getString("numberPhone"));
                    map.put("status", rs.getInt("status"));
                    map.put("roleid", rs.getInt("roleid"));
                    map.put("roleName", "staff");
                    map.put("createdAt", rs.getTimestamp("create_at") != null ? rs.getTimestamp("create_at").toString() : null);
                    map.put("avatar", rs.getString("avatar"));
                    return ResponseEntity.ok(map);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ResponseEntity.notFound().build();
    }

    // POST /api/admin/staff (create new staff - strictly roleid = 2)
    @PostMapping
    public ResponseEntity<?> createStaff(@RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String username = (String) body.get("username");
        String email = (String) body.get("email");
        String password = (String) body.get("password");
        String phone = (String) body.get("numberPhone");
        Integer status = body.get("status") != null ? Integer.parseInt(body.get("status").toString()) : 1;

        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Email is required"));
        }
        if (username == null || username.isBlank()) {
            username = email;
        }
        if (password == null || password.isBlank()) {
            password = "staff" + System.currentTimeMillis() % 10000;
        }

        // Check if email already exists
        String checkSql = "SELECT COUNT(*) FROM users WHERE email = ? OR username = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
            checkPs.setString(1, email);
            checkPs.setString(2, username);
            try (ResultSet rs = checkPs.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Email or username already exists"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        String hashedPassword = passwordEncoder.encode(password);
        String insertSql = "INSERT INTO users (name, username, email, password, numberPhone, roleid, status, create_at) " +
                           "VALUES (?, ?, ?, ?, ?, 2, ?, NOW())";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name != null ? name : "Staff");
            ps.setString(2, username);
            ps.setString(3, email);
            ps.setString(4, hashedPassword);
            ps.setString(5, phone != null ? phone : "");
            ps.setInt(6, status);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return ResponseEntity.ok(Map.of(
                                "success", true,
                                "id", rs.getInt(1),
                                "message", "Staff account created successfully"
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Failed to create staff account"));
    }

    // PUT /api/admin/staff/{id}
    @PutMapping("/{id}")
    public ResponseEntity<?> updateStaff(@PathVariable int id, @RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String phone = (String) body.get("numberPhone");
        String password = (String) body.get("password");
        Integer status = body.get("status") != null ? Integer.parseInt(body.get("status").toString()) : null;

        StringBuilder sql = new StringBuilder("UPDATE users SET updated_at = NOW()");
        List<Object> params = new ArrayList<>();

        if (name != null) {
            sql.append(", name = ?");
            params.add(name);
        }
        if (phone != null) {
            sql.append(", numberPhone = ?");
            params.add(phone);
        }
        if (status != null) {
            sql.append(", status = ?");
            params.add(status);
        }
        if (password != null && !password.isBlank()) {
            sql.append(", password = ?");
            params.add(passwordEncoder.encode(password));
        }

        sql.append(" WHERE id = ? AND roleid = 2");
        params.add(id);

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            boolean ok = ps.executeUpdate() > 0;
            return ok ? ResponseEntity.ok(Map.of("success", true, "message", "Staff updated successfully"))
                      : ResponseEntity.badRequest().body(Map.of("success", false, "message", "Staff not found or update failed"));
        } catch (SQLException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // DELETE /api/admin/staff/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteStaff(@PathVariable int id) {
        // Soft delete / delete
        String sql = "DELETE FROM users WHERE id = ? AND roleid = 2";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            boolean ok = ps.executeUpdate() > 0;
            return ok ? ResponseEntity.ok(Map.of("success", true, "message", "Staff deleted successfully"))
                      : ResponseEntity.badRequest().body(Map.of("success", false, "message", "Staff not found"));
        } catch (SQLException e) {
            // Foreign key fallback: deactivate
            try (Connection conn = DatabaseDA.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE users SET status = 0, updated_at = NOW() WHERE id = ? AND roleid = 2")) {
                ps.setInt(1, id);
                boolean ok = ps.executeUpdate() > 0;
                return ok ? ResponseEntity.ok(Map.of("success", true, "message", "Staff deactivated successfully (linked to orders)"))
                          : ResponseEntity.badRequest().body(Map.of("success", false, "message", "Failed to deactivate staff"));
            } catch (SQLException ex) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
            }
        }
    }
}
