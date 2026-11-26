package com.example.BEDACS3.Repository.impl;

import com.example.BEDACS3.Database.DatabaseDA;
import com.example.BEDACS3.Repository.HotelRepository;
import com.example.BEDACS3.Repository.entity.HotelEntity;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.*;

@Repository
public class HotelRepositoryImpl implements HotelRepository {

    @Override
    public List<HotelEntity> findAll() {
        List<HotelEntity> list = new ArrayList<>();
        String sql = "SELECT * FROM hotels";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public HotelEntity findById(int id) {
        String sql = "SELECT * FROM hotels WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public int insert(HotelEntity hotel) {
        String sql = "INSERT INTO hotels (name, address, phone, image_url, description, status, created_at) VALUES (?, ?, ?, ?, ?, ?, NOW())";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, hotel.getName());
            ps.setString(2, hotel.getAddress());
            ps.setString(3, hotel.getPhone());
            ps.setString(4, hotel.getImageUrl());
            ps.setString(5, hotel.getDescription());
            ps.setInt(6, hotel.getStatus());
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            // Fallback for legacy columns (active_status / logo)
            String fallbackSql = "INSERT INTO hotels (name, address, logo, active_status, created_at) VALUES (?, ?, ?, ?, NOW())";
            try (Connection conn = DatabaseDA.getConnection();
                 PreparedStatement ps = conn.prepareStatement(fallbackSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, hotel.getName());
                ps.setString(2, hotel.getAddress());
                ps.setString(3, hotel.getImageUrl());
                ps.setInt(4, hotel.getStatus());
                ps.executeUpdate();
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) return rs.getInt(1);
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
        return -1;
    }

    @Override
    public boolean update(HotelEntity hotel) {
        String sql = "UPDATE hotels SET name=?, address=?, phone=?, image_url=?, description=?, status=?, updated_at=NOW() WHERE id=?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hotel.getName());
            ps.setString(2, hotel.getAddress());
            ps.setString(3, hotel.getPhone());
            ps.setString(4, hotel.getImageUrl());
            ps.setString(5, hotel.getDescription());
            ps.setInt(6, hotel.getStatus());
            ps.setInt(7, hotel.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            // Fallback for legacy columns
            String fallbackSql = "UPDATE hotels SET name=?, address=?, logo=?, active_status=?, updated_at=NOW() WHERE id=?";
            try (Connection conn = DatabaseDA.getConnection();
                 PreparedStatement ps = conn.prepareStatement(fallbackSql)) {
                ps.setString(1, hotel.getName());
                ps.setString(2, hotel.getAddress());
                ps.setString(3, hotel.getImageUrl());
                ps.setInt(4, hotel.getStatus());
                ps.setInt(5, hotel.getId());
                return ps.executeUpdate() > 0;
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
        return false;
    }

    @Override
    public boolean delete(int id) {
        String sql = "DELETE FROM hotels WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            // Foreign key or usage in orders -> soft delete by setting status = 0
            try (Connection conn = DatabaseDA.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE hotels SET status = 0, updated_at = NOW() WHERE id = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate() > 0;
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
        return false;
    }

    @Override
    public List<Map<String, Object>> getRevenueByHotel() {
        List<Map<String, Object>> result = new ArrayList<>();
        // Query view_revenue_by_hotel or fallback to calculation
        String sql = "SELECT h.id, h.name, " +
                     "       COUNT(DISTINCT o.id) as orderCount, " +
                     "       COALESCE(SUM(CASE WHEN o.status = 'paid' THEN o.total ELSE 0 END), 0) as totalRevenue, " +
                     "       COALESCE(SUM(CASE WHEN o.status != 'paid' THEN 1 ELSE 0 END), 0) as unpaidOrders " +
                     "FROM hotels h " +
                     "LEFT JOIN address a ON a.hotel_id = h.id " +
                     "LEFT JOIN orders o ON o.addressid = a.id " +
                     "GROUP BY h.id, h.name";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("hotelId", rs.getInt("id"));
                row.put("hotelName", rs.getString("name"));
                row.put("totalRevenue", rs.getLong("totalRevenue"));
                row.put("orderCount", rs.getInt("orderCount"));
                row.put("unpaidOrders", rs.getInt("unpaidOrders"));
                result.add(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getStaffByHotel(int hotelId) {
        List<Map<String, Object>> result = new ArrayList<>();
        // Staff are users with ROLE_STAFF or staff (case-insensitive)
        String sql = "SELECT u.id, u.name, u.email, u.numberPhone, u.avatar, r.name as roleName " +
                     "FROM users u " +
                     "JOIN roles r ON u.roleid = r.id " +
                     "WHERE LOWER(r.name) IN ('role_staff', 'staff')";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("id", rs.getInt("id"));
                row.put("name", rs.getString("name"));
                row.put("email", rs.getString("email"));
                row.put("phone", rs.getString("numberPhone"));
                row.put("avatar", rs.getString("avatar"));
                row.put("role", rs.getString("roleName"));
                result.add(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    private HotelEntity mapRow(ResultSet rs) throws SQLException {
        HotelEntity h = new HotelEntity();
        h.setId(rs.getInt("id"));
        h.setName(rs.getString("name"));
        h.setAddress(rs.getString("address"));

        // Support both image_url and logo
        if (hasColumn(rs, "image_url")) {
            h.setImageUrl(rs.getString("image_url"));
        } else if (hasColumn(rs, "logo")) {
            h.setImageUrl(rs.getString("logo"));
        }

        if (hasColumn(rs, "phone")) {
            h.setPhone(rs.getString("phone"));
        }

        if (hasColumn(rs, "description")) {
            h.setDescription(rs.getString("description"));
        }

        // Support both status and active_status
        if (hasColumn(rs, "status")) {
            h.setStatus(rs.getInt("status"));
        } else if (hasColumn(rs, "active_status")) {
            h.setStatus(rs.getInt("active_status"));
        } else {
            h.setStatus(1);
        }

        if (hasColumn(rs, "created_at")) {
            h.setCreatedAt(rs.getTimestamp("created_at"));
        }
        if (hasColumn(rs, "updated_at")) {
            h.setUpdatedAt(rs.getTimestamp("updated_at"));
        }
        return h;
    }

    private boolean hasColumn(ResultSet rs, String columnName) {
        try {
            ResultSetMetaData rsmd = rs.getMetaData();
            int columns = rsmd.getColumnCount();
            for (int x = 1; x <= columns; x++) {
                if (columnName.equalsIgnoreCase(rsmd.getColumnName(x)) ||
                    columnName.equalsIgnoreCase(rsmd.getColumnLabel(x))) {
                    return true;
                }
            }
        } catch (SQLException ignored) {}
        return false;
    }
}

