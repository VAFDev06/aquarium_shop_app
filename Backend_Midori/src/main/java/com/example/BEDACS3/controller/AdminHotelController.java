package com.example.BEDACS3.controller;

import com.example.BEDACS3.Repository.HotelRepository;
import com.example.BEDACS3.Repository.entity.HotelEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/admin/hotels")
@CrossOrigin("*")
public class AdminHotelController {

    @Autowired
    private HotelRepository hotelRepository;

    // GET dashboard overview metrics
    @GetMapping("/overview")
    public ResponseEntity<?> getDashboardOverview() {
        Map<String, Object> overview = new HashMap<>();
        String sql = "SELECT " +
                     "  (SELECT COALESCE(SUM(total), 0) FROM orders WHERE status = 'paid') as totalRevenue, " +
                     "  (SELECT COUNT(*) FROM orders) as totalOrders, " +
                     "  (SELECT COUNT(*) FROM orders WHERE deliveryStatus = 'completed') as completedOrders, " +
                     "  (SELECT COUNT(*) FROM orders WHERE deliveryStatus IN ('pending', 'confirmed', 'preparing', 'delivering', 'delivered_to_reception')) as processingOrders, " +
                     "  (SELECT COUNT(*) FROM users u JOIN roles r ON u.roleid = r.id WHERE LOWER(r.name) IN ('user', 'role_user')) as customerCount, " +
                     "  (SELECT COUNT(*) FROM users u JOIN roles r ON u.roleid = r.id WHERE LOWER(r.name) IN ('staff', 'role_staff')) as staffCount, " +
                     "  (SELECT COUNT(*) FROM hotels) as hotelCount";
        try (java.sql.Connection conn = com.example.BEDACS3.Database.DatabaseDA.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                overview.put("totalRevenue", rs.getDouble("totalRevenue"));
                overview.put("totalOrders", rs.getInt("totalOrders"));
                overview.put("completedOrders", rs.getInt("completedOrders"));
                overview.put("processingOrders", rs.getInt("processingOrders"));
                overview.put("customerCount", rs.getInt("customerCount"));
                overview.put("staffCount", rs.getInt("staffCount"));
                overview.put("hotelCount", rs.getInt("hotelCount"));
            }
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
        }
        return ResponseEntity.ok(overview);
    }

    // GET all hotels
    @GetMapping
    public ResponseEntity<?> getAllHotels() {
        return ResponseEntity.ok(hotelRepository.findAll());
    }

    // GET hotel by id
    @GetMapping("/{id}")
    public ResponseEntity<?> getHotelById(@PathVariable int id) {
        HotelEntity h = hotelRepository.findById(id);
        if (h == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(h);
    }

    // POST create hotel
    @PostMapping
    public ResponseEntity<?> createHotel(@RequestBody HotelEntity hotel) {
        int newId = hotelRepository.insert(hotel);
        if (newId > 0) {
            return ResponseEntity.ok(Map.of("success", true, "id", newId, "message", "Hotel created successfully"));
        }
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Failed to create hotel"));
    }

    // PUT update hotel
    @PutMapping("/{id}")
    public ResponseEntity<?> updateHotel(@PathVariable int id, @RequestBody HotelEntity hotel) {
        hotel.setId(id);
        boolean ok = hotelRepository.update(hotel);
        return ok ? ResponseEntity.ok(Map.of("success", true, "message", "Hotel updated"))
                  : ResponseEntity.badRequest().body(Map.of("success", false, "message", "Update failed"));
    }

    // DELETE hotel
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteHotel(@PathVariable int id) {
        boolean ok = hotelRepository.delete(id);
        return ok ? ResponseEntity.ok(Map.of("success", true, "message", "Hotel deleted"))
                  : ResponseEntity.badRequest().body(Map.of("success", false, "message", "Delete failed"));
    }

    // GET revenue stats by hotel
    @GetMapping("/revenue")
    public ResponseEntity<?> getRevenueByHotel() {
        return ResponseEntity.ok(hotelRepository.getRevenueByHotel());
    }

    // GET staff accounts
    @GetMapping("/{id}/staff")
    public ResponseEntity<?> getStaffByHotel(@PathVariable int id) {
        return ResponseEntity.ok(hotelRepository.getStaffByHotel(id));
    }

    // GET all staff (no hotel filter)
    @GetMapping("/staff")
    public ResponseEntity<?> getAllStaff() {
        return ResponseEntity.ok(hotelRepository.getStaffByHotel(-1));
    }

    // GET all orders for admin inspection
    @GetMapping("/orders")
    public ResponseEntity<?> getAllOrders() {
        List<Map<String, Object>> list = new java.util.ArrayList<>();
        String sql = "SELECT o.id as orderId, o.total, o.status as paymentStatus, o.deliveryStatus, " +
                     "       o.created_at as orderDate, o.staff_id as staffId, u_staff.name as staffName, " +
                     "       h.name as hotelName, a.room_number as roomNumber, a.guest_name as guestName, a.guest_phone as guestPhone " +
                     "FROM orders o " +
                     "LEFT JOIN address a ON o.addressid = a.id " +
                     "LEFT JOIN hotels h ON a.hotel_id = h.id " +
                     "LEFT JOIN users u_staff ON o.staff_id = u_staff.id " +
                     "ORDER BY o.created_at DESC";
        try (java.sql.Connection conn = com.example.BEDACS3.Database.DatabaseDA.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> map = new HashMap<>();
                map.put("orderId", rs.getInt("orderId"));
                map.put("total", rs.getDouble("total"));
                map.put("paymentStatus", rs.getString("paymentStatus"));
                map.put("deliveryStatus", rs.getString("deliveryStatus"));
                map.put("orderDate", rs.getTimestamp("orderDate") != null ? rs.getTimestamp("orderDate").toString() : null);
                map.put("staffId", rs.getObject("staffId"));
                map.put("staffName", rs.getString("staffName"));
                map.put("hotelName", rs.getString("hotelName"));
                map.put("roomNumber", rs.getString("roomNumber"));
                map.put("guestName", rs.getString("guestName"));
                map.put("guestPhone", rs.getString("guestPhone"));
                list.add(map);
            }
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
        }
        return ResponseEntity.ok(list);
    }

    // PUT assign staff to order
    @PutMapping("/orders/{orderId}/assign/{staffId}")
    public ResponseEntity<?> assignStaffToOrder(@PathVariable int orderId, @PathVariable int staffId) {
        String sql = "UPDATE orders SET staff_id = ?, deliveryStatus = CASE WHEN deliveryStatus = 'pending' THEN 'preparing' ELSE deliveryStatus END, updated_at = NOW() WHERE id = ?";
        try (java.sql.Connection conn = com.example.BEDACS3.Database.DatabaseDA.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, staffId);
            ps.setInt(2, orderId);
            boolean ok = ps.executeUpdate() > 0;
            return ok ? ResponseEntity.ok(Map.of("success", true, "message", "Staff assigned successfully"))
                      : ResponseEntity.badRequest().body(Map.of("success", false, "message", "Order not found"));
        } catch (java.sql.SQLException e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}

