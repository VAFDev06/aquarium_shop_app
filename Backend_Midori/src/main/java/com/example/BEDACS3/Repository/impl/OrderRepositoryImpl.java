package com.example.BEDACS3.Repository.impl;

import com.example.BEDACS3.Database.DatabaseDA;
import com.example.BEDACS3.Repository.OrderRepository;
import com.example.BEDACS3.Service.model.cart.CartItemRequest;
import com.example.BEDACS3.Service.model.order.OrderDTO;
import com.example.BEDACS3.Service.model.order.OrderItemDTO;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class OrderRepositoryImpl implements OrderRepository {

    @Override
    public List<OrderDTO> findOrdersByUserAndStatus(String email, int tabStatus) {
        List<OrderDTO> list = new ArrayList<>();
        String statusCondition;
        if (tabStatus == 0) {
            statusCondition = "o.deliveryStatus IN ('pending', 'confirmed', 'preparing')";
        } else if (tabStatus == 1) {
            statusCondition = "o.deliveryStatus IN ('delivering', 'delivered_to_reception')";
        } else {
            statusCondition = "o.deliveryStatus = 'completed'";
        }

        String sql = "SELECT o.id, o.total, o.created_at, o.status, o.deliveryStatus, o.staff_id, u_staff.name as staffName, " +
                "       h.name as hotelName, ad.room_number, ad.guest_name, ad.guest_phone, ad.note, " +
                "       CONCAT('Room ', ad.room_number, ' - ', h.name) as fullAddress " +
                "FROM orders o " +
                "JOIN users u ON o.userId = u.id " +
                "LEFT JOIN address ad ON o.addressid = ad.id " +
                "LEFT JOIN hotels h ON ad.hotel_id = h.id " +
                "LEFT JOIN users u_staff ON o.staff_id = u_staff.id " +
                "WHERE u.email = ? AND " + statusCondition + " " +
                "ORDER BY o.created_at DESC";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                OrderDTO order = new OrderDTO();
                order.setId(rs.getInt("id"));
                order.setTotalPrice(rs.getDouble("total"));
                order.setStatus(tabStatus);
                Timestamp createdAt = rs.getTimestamp("created_at");
                order.setOrderDate(createdAt != null ? createdAt.toString() : "");
                order.setAddressDetail(rs.getString("fullAddress"));
                order.setPaymentStatus(rs.getString("status"));
                order.setDeliveryStatusStr(rs.getString("deliveryStatus"));
                order.setHotelName(rs.getString("hotelName"));
                order.setRoomNumber(rs.getString("room_number"));
                order.setGuestName(rs.getString("guest_name"));
                order.setGuestPhone(rs.getString("guest_phone"));
                order.setNote(rs.getString("note"));
                order.setStaffId((Integer) rs.getObject("staff_id"));
                order.setStaffName(rs.getString("staffName"));

                list.add(order);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<OrderItemDTO> findOrderItemsByOrderId(int orderId) {
        List<OrderItemDTO> list = new ArrayList<>();

        String sql = "SELECT od.productId, od.productName, od.price, od.productQuantity, " +
                "       (SELECT image_path FROM product_images WHERE product_id = od.productId LIMIT 1) as image_path " +
                "FROM orderdetails od " +
                "WHERE od.orderId = ?";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, orderId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                OrderItemDTO item = new OrderItemDTO();
                item.setProductId(rs.getInt("productId"));
                item.setProductName(rs.getString("productName"));
                item.setPrice(rs.getDouble("price"));
                item.setQuantity(rs.getInt("productQuantity"));
                item.setProductImage(rs.getString("image_path"));
                list.add(item);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean placeOrder(int userId, int addressId, double totalAmount, String paymentMethod, List<CartItemRequest> items) {
        Connection conn = null;
        try {
            conn = DatabaseDA.getConnection();
            conn.setAutoCommit(false);

            if (items == null || items.isEmpty()) {
                throw new IllegalArgumentException("Cart is empty.");
            }

            // 0a. Verify delivery address belongs to current user
            String checkAddressSql = "SELECT id FROM address WHERE id = ? AND userId = ?";
            try (PreparedStatement psAddr = conn.prepareStatement(checkAddressSql)) {
                psAddr.setInt(1, addressId);
                psAddr.setInt(2, userId);
                try (ResultSet rsAddr = psAddr.executeQuery()) {
                    if (!rsAddr.next()) {
                        throw new IllegalArgumentException("Invalid delivery address.");
                    }
                }
            }

            // 0b. Validate quantity, stock, and fetch authoritative DB prices & names
            java.util.Map<Integer, Double> dbPrices = new java.util.HashMap<>();
            java.util.Map<Integer, String> dbNames = new java.util.HashMap<>();
            double authoritativeSubtotal = 0.0;

            String checkStockSql = "SELECT name, price, quantity FROM products WHERE id = ? FOR UPDATE";
            try (PreparedStatement psStock = conn.prepareStatement(checkStockSql)) {
                for (CartItemRequest item : items) {
                    if (item.getQuantity() < 1) {
                        throw new IllegalArgumentException("Quantity must be at least 1.");
                    }
                    psStock.setInt(1, item.getProductId());
                    try (ResultSet rsStock = psStock.executeQuery()) {
                        if (!rsStock.next()) {
                            throw new IllegalArgumentException("Product not found: " + item.getProductName());
                        }
                        int availableStock = rsStock.getInt("quantity");
                        String prodName = rsStock.getString("name");
                        double dbPrice = rsStock.getDouble("price");
                        if (item.getQuantity() > availableStock) {
                            throw new IllegalStateException("Only " + availableStock + " items are available for " + prodName + ".");
                        }
                        dbPrices.put(item.getProductId(), dbPrice);
                        dbNames.put(item.getProductId(), prodName);
                        authoritativeSubtotal += dbPrice * item.getQuantity();
                    }
                }
            }

            // Guard against negative or tampered underpayment totalAmount
            double effectiveTotal = Math.max(totalAmount, authoritativeSubtotal);

            // 1. Decrease product stock
            String sqlStockDecrease = "UPDATE products SET quantity = quantity - ? WHERE id = ? AND quantity >= ?";
            try (PreparedStatement psStockDec = conn.prepareStatement(sqlStockDecrease)) {
                for (CartItemRequest item : items) {
                    psStockDec.setInt(1, item.getQuantity());
                    psStockDec.setInt(2, item.getProductId());
                    psStockDec.setInt(3, item.getQuantity());
                    int rows = psStockDec.executeUpdate();
                    if (rows <= 0) {
                        throw new IllegalStateException("Insufficient stock for: " + dbNames.getOrDefault(item.getProductId(), item.getProductName()));
                    }
                }
            }

            String orderStatus = ("ZaloPay".equalsIgnoreCase(paymentMethod) || "VISA".equalsIgnoreCase(paymentMethod)) ? "paid" : "pending";

            // 2. Save order
            int orderId = 0;
            String sqlOrder = "INSERT INTO orders (userId, addressid, total, status, deliveryStatus, created_at) VALUES (?, ?, ?, ?, ?, NOW())";
            try (PreparedStatement psOrder = conn.prepareStatement(sqlOrder, Statement.RETURN_GENERATED_KEYS)) {
                psOrder.setInt(1, userId);
                psOrder.setInt(2, addressId);
                psOrder.setDouble(3, effectiveTotal);
                psOrder.setString(4, orderStatus);
                psOrder.setString(5, "pending");
                psOrder.executeUpdate();

                try (ResultSet rs = psOrder.getGeneratedKeys()) {
                    if (rs.next()) {
                        orderId = rs.getInt(1);
                    }
                }
            }

            // 3. Save orderdetails & delete only this user's cart items
            String sqlDetail = "INSERT INTO orderdetails (orderId, productId, productQuantity, price, productName) VALUES (?, ?, ?, ?, ?)";
            String sqlDeleteCart = "DELETE FROM cart WHERE id = ? AND userId = ?";
            try (PreparedStatement psDetail = conn.prepareStatement(sqlDetail);
                 PreparedStatement psDeleteCart = conn.prepareStatement(sqlDeleteCart)) {
                for (CartItemRequest item : items) {
                    String prodName = dbNames.getOrDefault(item.getProductId(), item.getProductName());
                    if (prodName != null && prodName.length() > 30) {
                        prodName = prodName.substring(0, 30);
                    }
                    psDetail.setInt(1, orderId);
                    psDetail.setInt(2, item.getProductId());
                    psDetail.setInt(3, item.getQuantity());
                    psDetail.setDouble(4, dbPrices.getOrDefault(item.getProductId(), item.getPrice()));
                    psDetail.setString(5, prodName);
                    psDetail.addBatch();

                    if (item.getCartId() > 0) {
                        psDeleteCart.setInt(1, item.getCartId());
                        psDeleteCart.setInt(2, userId);
                        psDeleteCart.addBatch();
                    }
                }

                psDetail.executeBatch();
                psDeleteCart.executeBatch();
            }
            conn.commit();
            return true;
        } catch (Exception e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) {}
            }
            e.printStackTrace();
            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }
            throw new RuntimeException(e.getMessage());
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ex) {}
            }
        }
    }

    @Override
    public List<OrderDTO> findOrdersByStatus(String deliveryStatus) {
        List<OrderDTO> list = new ArrayList<>();
        String status = deliveryStatus != null ? deliveryStatus.trim().toLowerCase() : "all";
        boolean isAll = "all".equals(status);
        boolean isNew = "new".equals(status) || "confirmed".equals(status) || "pending".equals(status);

        String whereClause = "";
        if (!isAll) {
            if (isNew) {
                whereClause = "WHERE (LOWER(o.deliveryStatus) IN ('pending', 'confirmed', 'new') OR o.deliveryStatus IS NULL) ";
            } else {
                whereClause = "WHERE LOWER(o.deliveryStatus) = ? ";
            }
        }

        String sql = "SELECT o.id, o.total, o.created_at, o.status, o.deliveryStatus, o.staff_id, u_staff.name as staffName, " +
                "       h.name as hotelName, ad.room_number, ad.guest_name, ad.guest_phone, ad.note, " +
                "       CONCAT('Room ', ad.room_number, ' - ', h.name) as fullAddress " +
                "FROM orders o " +
                "LEFT JOIN address ad ON o.addressid = ad.id " +
                "LEFT JOIN hotels h ON ad.hotel_id = h.id " +
                "LEFT JOIN users u_staff ON o.staff_id = u_staff.id " +
                whereClause +
                "ORDER BY o.created_at DESC";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!isAll && !isNew) {
                ps.setString(1, status);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                OrderDTO order = new OrderDTO();
                order.setId(rs.getInt("id"));
                order.setTotalPrice(rs.getDouble("total"));
                Timestamp createdAt = rs.getTimestamp("created_at");
                order.setOrderDate(createdAt != null ? createdAt.toString() : "");
                order.setAddressDetail(rs.getString("fullAddress"));
                order.setPaymentStatus(rs.getString("status"));
                order.setDeliveryStatusStr(rs.getString("deliveryStatus"));
                order.setHotelName(rs.getString("hotelName"));
                order.setRoomNumber(rs.getString("room_number"));
                order.setGuestName(rs.getString("guest_name"));
                order.setGuestPhone(rs.getString("guest_phone"));
                order.setNote(rs.getString("note"));
                order.setStaffId((Integer) rs.getObject("staff_id"));
                order.setStaffName(rs.getString("staffName"));
                list.add(order);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    @Override
    public List<OrderDTO> findOrdersByStaff(int staffId) {
        List<OrderDTO> list = new ArrayList<>();
        String sql = "SELECT o.id, o.total, o.created_at, o.status, o.deliveryStatus, o.staff_id, u_staff.name as staffName, " +
                "       h.name as hotelName, ad.room_number, ad.guest_name, ad.guest_phone, ad.note, " +
                "       CONCAT('Room ', ad.room_number, ' - ', h.name) as fullAddress " +
                "FROM orders o " +
                "LEFT JOIN address ad ON o.addressid = ad.id " +
                "LEFT JOIN hotels h ON ad.hotel_id = h.id " +
                "LEFT JOIN users u_staff ON o.staff_id = u_staff.id " +
                "WHERE o.staff_id = ? " +
                "ORDER BY o.created_at DESC";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, staffId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                OrderDTO order = new OrderDTO();
                order.setId(rs.getInt("id"));
                order.setTotalPrice(rs.getDouble("total"));
                Timestamp createdAt = rs.getTimestamp("created_at");
                order.setOrderDate(createdAt != null ? createdAt.toString() : "");
                order.setAddressDetail(rs.getString("fullAddress"));
                order.setPaymentStatus(rs.getString("status"));
                order.setDeliveryStatusStr(rs.getString("deliveryStatus"));
                order.setHotelName(rs.getString("hotelName"));
                order.setRoomNumber(rs.getString("room_number"));
                order.setGuestName(rs.getString("guest_name"));
                order.setGuestPhone(rs.getString("guest_phone"));
                order.setNote(rs.getString("note"));
                order.setStaffId((Integer) rs.getObject("staff_id"));
                order.setStaffName(rs.getString("staffName"));
                list.add(order);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    @Override
    public java.util.Map<String, Object> getStaffDashboardMetrics(int staffId) {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        String sql = "SELECT " +
                "  SUM(CASE WHEN LOWER(deliveryStatus) IN ('pending', 'confirmed', 'new') OR deliveryStatus IS NULL THEN 1 ELSE 0 END) as newOrders, " +
                "  SUM(CASE WHEN LOWER(deliveryStatus) = 'preparing' THEN 1 ELSE 0 END) as preparingOrders, " +
                "  SUM(CASE WHEN LOWER(deliveryStatus) = 'delivering' THEN 1 ELSE 0 END) as deliveringOrders, " +
                "  SUM(CASE WHEN LOWER(deliveryStatus) = 'completed' THEN 1 ELSE 0 END) as completedOrders, " +
                "  SUM(CASE WHEN staff_id = ? THEN 1 ELSE 0 END) as myOrders " +
                "FROM orders";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, staffId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                map.put("newOrders", rs.getInt("newOrders"));
                map.put("preparingOrders", rs.getInt("preparingOrders"));
                map.put("deliveringOrders", rs.getInt("deliveringOrders"));
                map.put("completedOrders", rs.getInt("completedOrders"));
                map.put("myOrders", rs.getInt("myOrders"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return map;
    }

    @Override
    public boolean claimOrder(int orderId, int staffId) {
        String sql = "UPDATE orders SET staff_id = ?, deliveryStatus = 'preparing', updated_at = NOW() " +
                     "WHERE id = ? AND (LOWER(deliveryStatus) IN ('pending', 'confirmed', 'new') OR deliveryStatus IS NULL) AND staff_id IS NULL";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, staffId);
            ps.setInt(2, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    @Override
    public boolean updateOrderDeliveryStatus(int orderId, int staffId, String newStatus) {
        // Only STAFF who claimed this order (or ADMIN) can update it
        // When completing an order, also set payment status to 'paid'
        String sql = "UPDATE orders SET deliveryStatus = ?, " +
                     "status = CASE WHEN LOWER(?) = 'completed' THEN 'paid' ELSE status END, " +
                     "updated_at = NOW() WHERE id = ? AND (staff_id = ? OR staff_id IS NULL)";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setString(2, newStatus);
            ps.setInt(3, orderId);
            ps.setInt(4, staffId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    @Override
    public OrderDTO findOrderDetailById(int orderId) {
        String sql = "SELECT o.id, o.userId, o.total, o.created_at, o.status, o.deliveryStatus, o.staff_id, u_staff.name as staffName, " +
                "       h.name as hotelName, ad.room_number, ad.guest_name, ad.guest_phone, ad.note, " +
                "       CONCAT('Room ', ad.room_number, ' - ', h.name) as fullAddress " +
                "FROM orders o " +
                "LEFT JOIN address ad ON o.addressid = ad.id " +
                "LEFT JOIN hotels h ON ad.hotel_id = h.id " +
                "LEFT JOIN users u_staff ON o.staff_id = u_staff.id " +
                "WHERE o.id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                OrderDTO order = new OrderDTO();
                order.setId(rs.getInt("id"));
                order.setUserId(rs.getInt("userId"));
                order.setTotalPrice(rs.getDouble("total"));
                Timestamp createdAt = rs.getTimestamp("created_at");
                order.setOrderDate(createdAt != null ? createdAt.toString() : "");
                order.setAddressDetail(rs.getString("fullAddress"));
                order.setPaymentStatus(rs.getString("status"));
                order.setDeliveryStatusStr(rs.getString("deliveryStatus"));
                order.setHotelName(rs.getString("hotelName"));
                order.setRoomNumber(rs.getString("room_number"));
                order.setGuestName(rs.getString("guest_name"));
                order.setGuestPhone(rs.getString("guest_phone"));
                order.setNote(rs.getString("note"));
                order.setStaffId((Integer) rs.getObject("staff_id"));
                order.setStaffName(rs.getString("staffName"));
                // Fetch product items for this order
                order.setItems(findOrderItemsByOrderId(orderId));
                return order;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
}