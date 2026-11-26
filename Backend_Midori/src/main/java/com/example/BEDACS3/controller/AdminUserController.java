package com.example.BEDACS3.controller;

import com.example.BEDACS3.Database.DatabaseDA;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.sql.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin/users")
@CrossOrigin("*")
public class AdminUserController {

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    // GET /api/admin/users (gets all users or customers, showing their role and status)
    @GetMapping
    public ResponseEntity<?> getAllUsers() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT u.id, u.name, u.username, u.email, u.numberPhone, u.status, u.roleid, " +
                     "       r.name as roleName, u.create_at, u.avatar " +
                     "FROM users u " +
                     "JOIN roles r ON u.roleid = r.id " +
                     "ORDER BY u.id DESC";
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
                map.put("roleName", rs.getString("roleName"));
                map.put("createdAt", rs.getTimestamp("create_at") != null ? rs.getTimestamp("create_at").toString() : null);
                map.put("avatar", rs.getString("avatar"));
                list.add(map);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ResponseEntity.ok(list);
    }

    // GET /api/admin/users/{id}
    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable int id) {
        String sql = "SELECT u.id, u.name, u.username, u.email, u.numberPhone, u.status, u.roleid, " +
                     "       r.name as roleName, u.create_at, u.avatar " +
                     "FROM users u " +
                     "JOIN roles r ON u.roleid = r.id " +
                     "WHERE u.id = ?";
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
                    map.put("roleName", rs.getString("roleName"));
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

    // PUT /api/admin/users/{id} (edit name, phone, status, or reset password)
    // Strictly prevent arbitrary elevation to ADMIN (roleid = 1)
    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable int id, @RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String phone = (String) body.get("numberPhone");
        String password = (String) body.get("password");
        Integer status = body.get("status") != null ? Integer.parseInt(body.get("status").toString()) : null;
        Integer newRoleId = body.get("roleid") != null ? Integer.parseInt(body.get("roleid").toString()) : null;

        // Security check: cannot set roleid = 1 (ADMIN)
        if (newRoleId != null && newRoleId == 1) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Cannot promote user to ADMIN directly"));
        }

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
        if (newRoleId != null && (newRoleId == 2 || newRoleId == 3)) {
            sql.append(", roleid = ?");
            params.add(newRoleId);
        }
        if (password != null && !password.isBlank()) {
            sql.append(", password = ?");
            params.add(passwordEncoder.encode(password));
        }

        sql.append(" WHERE id = ?");
        params.add(id);

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            boolean ok = ps.executeUpdate() > 0;
            return ok ? ResponseEntity.ok(Map.of("success", true, "message", "User updated successfully"))
                      : ResponseEntity.badRequest().body(Map.of("success", false, "message", "User not found or update failed"));
        } catch (SQLException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // DELETE /api/admin/users/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable int id) {
        String sql = "DELETE FROM users WHERE id = ? AND roleid != 1"; // Cannot delete ADMIN
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            boolean ok = ps.executeUpdate() > 0;
            return ok ? ResponseEntity.ok(Map.of("success", true, "message", "User deleted successfully"))
                      : ResponseEntity.badRequest().body(Map.of("success", false, "message", "User not found or cannot delete ADMIN"));
        } catch (SQLException e) {
            // Foreign key fallback: soft deactivate
            try (Connection conn = DatabaseDA.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE users SET status = 0, updated_at = NOW() WHERE id = ? AND roleid != 1")) {
                ps.setInt(1, id);
                boolean ok = ps.executeUpdate() > 0;
                return ok ? ResponseEntity.ok(Map.of("success", true, "message", "User deactivated (linked to existing orders)"))
                          : ResponseEntity.badRequest().body(Map.of("success", false, "message", "Failed to deactivate user"));
            } catch (SQLException ex) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
            }
        }
    }
}
