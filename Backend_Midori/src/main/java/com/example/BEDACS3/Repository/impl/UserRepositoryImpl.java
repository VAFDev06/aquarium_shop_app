package com.example.BEDACS3.Repository.impl;

import com.example.BEDACS3.Database.DatabaseDA;
import com.example.BEDACS3.Repository.UserRepository;
import com.example.BEDACS3.Repository.entity.UserEntity;
import com.example.BEDACS3.Service.model.address.AddressDTO;
import com.example.BEDACS3.Service.model.address.HotelDTO;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class UserRepositoryImpl implements UserRepository {

    @Override
    public UserEntity findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                UserEntity user = new UserEntity();
                user.setId(rs.getInt("id"));
                user.setName(rs.getString("name"));
                user.setUsername(rs.getString("username"));
                user.setEmail(rs.getString("email"));
                user.setPassword(rs.getString("password"));
                user.setNumberPhone(rs.getString("numberPhone"));
                user.setAvatar(rs.getString("avatar"));
                user.setRoleid(rs.getInt("roleid"));
                return user;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean existsByEmail(String email) {
        String sql = "SELECT count(*) FROM users WHERE email = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public UserEntity save(UserEntity user) {
        String sql = "INSERT INTO users (name, username, email, password, numberPhone, roleid, create_at) VALUES (?, ?, ?, ?, ?, ?, NOW())";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, user.getName());
            ps.setString(2, user.getUsername());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getPassword());
            ps.setString(5, user.getNumberPhone());
            ps.setInt(6, user.getRoleid());

            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    user.setId(rs.getInt(1));
                    return user;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public UserEntity getNameReviewById(Integer userId) {
        UserEntity user = null;
        String sql = "SELECT name FROM users WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    user = new UserEntity();
                    user.setName(rs.getString("name"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return user;
    }

    @Override
    public boolean updateUserInfo(String email, String name, String phone, String avatar) {
        String sql = "UPDATE users SET name = ?, numberPhone = ?, avatar = ? WHERE email = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, avatar);
            ps.setString(4, email);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public List<AddressDTO> getMyAddresses(int userId) {
        List<AddressDTO> list = new ArrayList<>();
        String sql = "SELECT a.id, a.hotel_id, h.name as hotelName, a.room_number, a.guest_name, " +
                "CONCAT('Room ', a.room_number, ' - ', h.name) as fullAddress " +
                "FROM address a " +
                "JOIN hotels h ON a.hotel_id = h.id " +
                "WHERE a.userId = ?";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                AddressDTO dto = new AddressDTO();
                dto.setId(rs.getInt("id"));
                dto.setHotelId(rs.getInt("hotel_id"));
                dto.setHotelName(rs.getString("hotelName"));
                dto.setRoomNumber(rs.getString("room_number"));
                dto.setGuestName(rs.getString("guest_name"));
                dto.setFullAddress(rs.getString("fullAddress"));
                list.add(dto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean insertAddress(int userId, int hotelId, String roomNumber, String guestName) {
        String sql = "INSERT INTO address (userId, hotel_id, room_number, guest_name, create_at) VALUES (?, ?, ?, ?, NOW())";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, hotelId);
            ps.setString(3, roomNumber);
            ps.setString(4, guestName);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean updateAddress(int id, int userId, int hotelId, String roomNumber, String guestName) {
        String sql = "UPDATE address SET hotel_id = ?, room_number = ?, guest_name = ?, updated_at = NOW() WHERE id = ? AND userId = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hotelId);
            ps.setString(2, roomNumber);
            ps.setString(3, guestName);
            ps.setInt(4, id);
            ps.setInt(5, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean deleteAddress(int id, int userId) {
        String sql = "DELETE FROM address WHERE id = ? AND userId = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public List<HotelDTO> getAllHotels() {
        List<HotelDTO> list = new ArrayList<>();
        String sql = "SELECT id, name FROM hotels WHERE status = 1";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                HotelDTO h = new HotelDTO();
                h.setId(rs.getInt("id"));
                h.setName(rs.getString("name"));
                list.add(h);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public Map<String, Integer> getOrderCounts(int userId) {
        Map<String, Integer> counts = new HashMap<>();
        counts.put("pendingCount", 0);
        counts.put("shippingCount", 0);
        counts.put("completedCount", 0);

        String sql = "SELECT deliveryStatus, COUNT(*) as total FROM orders WHERE userId = ? GROUP BY deliveryStatus";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String status = rs.getString("deliveryStatus");
                int total = rs.getInt("total");
                if (status == null) continue;

                String normalized = status.trim().toLowerCase();
                if ("pending".equals(normalized) || "confirmed".equals(normalized) || "preparing".equals(normalized)) {
                    counts.merge("pendingCount", total, Integer::sum);
                } else if ("shipping".equals(normalized) || "delivering".equals(normalized) || "delivered_to_reception".equals(normalized)) {
                    counts.merge("shippingCount", total, Integer::sum);
                } else if ("delivered".equals(normalized) || "completed".equals(normalized)) {
                    counts.merge("completedCount", total, Integer::sum);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return counts;
    }

    @Override
    public boolean updateCartQuantity(int cartId, int userId, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        String sqlCheck = "SELECT p.name, p.quantity as stock FROM cart c JOIN products p ON c.productId = p.id WHERE c.id = ? AND c.userId = ?";
        try (Connection conn = DatabaseDA.getConnection()) {
            try (PreparedStatement psCheck = conn.prepareStatement(sqlCheck)) {
                psCheck.setInt(1, cartId);
                psCheck.setInt(2, userId);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next()) {
                        int stock = rs.getInt("stock");
                        if (quantity > stock) {
                            throw new IllegalStateException("Only " + stock + " items are available.");
                        }
                    } else {
                        return false;
                    }
                }
            }

            String sql = "UPDATE cart SET quantity = ?, updated_at = NOW() WHERE id = ? AND userId = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, quantity);
                ps.setInt(2, cartId);
                ps.setInt(3, userId);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    @Override
    public boolean updatePassword(String email, String newPasswordHashed) {
        String sql = "UPDATE users SET password = ? WHERE email = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPasswordHashed);
            ps.setString(2, email);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public UserEntity findById(int id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                UserEntity user = new UserEntity();
                user.setId(rs.getInt("id"));
                user.setName(rs.getString("name"));
                user.setAvatar(rs.getString("avatar"));
                user.setRoleid(rs.getInt("roleid"));
                return user;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public String getRoleName(int roleid) {
        String sql = "SELECT name FROM roles WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roleid);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("name");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "user";
    }
}