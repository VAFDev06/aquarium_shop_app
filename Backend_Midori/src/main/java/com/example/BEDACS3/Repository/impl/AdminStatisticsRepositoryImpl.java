package com.example.BEDACS3.Repository.impl;

import com.example.BEDACS3.Database.DatabaseDA;
import com.example.BEDACS3.Repository.AdminStatisticsRepository;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

@Repository
public class AdminStatisticsRepositoryImpl implements AdminStatisticsRepository {

    @Override
    public Map<String, Object> getOverview(String fromDate, String toDate) {
        Map<String, Object> map = new HashMap<>();
        StringBuilder dateFilter = new StringBuilder();
        List<String> params = new ArrayList<>();

        if (fromDate != null && !fromDate.isBlank()) {
            dateFilter.append(" AND created_at >= ?");
            params.add(fromDate.trim() + " 00:00:00");
        }
        if (toDate != null && !toDate.isBlank()) {
            dateFilter.append(" AND created_at <= ?");
            params.add(toDate.trim() + " 23:59:59");
        }

        String filter = dateFilter.toString();

        String sql = "SELECT " +
                "  (SELECT COALESCE(SUM(total), 0) FROM orders WHERE status = 'paid'" + filter + ") as totalRevenue, " +
                "  (SELECT COUNT(*) FROM orders WHERE 1=1" + filter + ") as totalOrders, " +
                "  (SELECT COUNT(*) FROM orders WHERE deliveryStatus = 'completed'" + filter + ") as completedOrders, " +
                "  (SELECT COUNT(*) FROM orders WHERE deliveryStatus IN ('pending', 'confirmed', 'preparing', 'delivering', 'delivered_to_reception')" + filter + ") as processingOrders, " +
                "  (SELECT COUNT(*) FROM orders WHERE deliveryStatus = 'delivering'" + filter + ") as deliveringOrders, " +
                "  (SELECT COUNT(*) FROM orders WHERE deliveryStatus = 'cancelled'" + filter + ") as cancelledOrders, " +
                "  (SELECT COUNT(*) FROM users u JOIN roles r ON u.roleid = r.id WHERE LOWER(r.name) IN ('user', 'role_user')) as customerCount, " +
                "  (SELECT COUNT(*) FROM users u JOIN roles r ON u.roleid = r.id WHERE LOWER(r.name) IN ('staff', 'role_staff')) as staffCount, " +
                "  (SELECT COUNT(*) FROM hotels) as hotelCount";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int paramIndex = 1;
            // The subqueries totalRevenue, totalOrders, completedOrders, processingOrders, deliveringOrders, cancelledOrders each use params
            for (int sub = 0; sub < 6; sub++) {
                for (String p : params) {
                    ps.setString(paramIndex++, p);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    map.put("totalRevenue", rs.getDouble("totalRevenue"));
                    map.put("totalOrders", rs.getInt("totalOrders"));
                    map.put("completedOrders", rs.getInt("completedOrders"));
                    map.put("processingOrders", rs.getInt("processingOrders"));
                    map.put("deliveringOrders", rs.getInt("deliveringOrders"));
                    map.put("cancelledOrders", rs.getInt("cancelledOrders"));
                    map.put("customerCount", rs.getInt("customerCount"));
                    map.put("staffCount", rs.getInt("staffCount"));
                    map.put("hotelCount", rs.getInt("hotelCount"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    @Override
    public List<Map<String, Object>> getHourlyRevenue(String date) {
        List<Map<String, Object>> list = new ArrayList<>();
        String targetDate = (date != null && !date.isBlank()) ? date.trim() : null;

        String sql = "SELECT HOUR(created_at) as hourNum, COUNT(*) as orderCount, " +
                "COALESCE(SUM(CASE WHEN LOWER(status) = 'paid' THEN total ELSE 0 END), 0) as revenue " +
                "FROM orders " +
                "WHERE DATE(created_at) = " + (targetDate != null ? "DATE(?)" : "CURDATE()") + " " +
                "GROUP BY HOUR(created_at) " +
                "ORDER BY hourNum ASC";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (targetDate != null) {
                ps.setString(1, targetDate);
            }

            // Fill all 24 hours (0-23)
            Map<Integer, Map<String, Object>> hourMap = new HashMap<>();
            for (int h = 0; h < 24; h++) {
                Map<String, Object> item = new HashMap<>();
                item.put("hour", String.format("%02d:00", h));
                item.put("hourNum", h);
                item.put("orderCount", 0);
                item.put("revenue", 0.0);
                hourMap.put(h, item);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int h = rs.getInt("hourNum");
                    if (hourMap.containsKey(h)) {
                        hourMap.get(h).put("orderCount", rs.getInt("orderCount"));
                        hourMap.get(h).put("revenue", rs.getDouble("revenue"));
                    }
                }
            }

            for (int h = 0; h < 24; h++) {
                list.add(hourMap.get(h));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> getDailyRevenue(String fromDate, String toDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT DATE(created_at) as orderDate, COUNT(*) as orderCount, " +
                "COALESCE(SUM(CASE WHEN LOWER(status) = 'paid' THEN total ELSE 0 END), 0) as revenue " +
                "FROM orders WHERE 1=1 ");

        List<String> params = new ArrayList<>();
        if (fromDate != null && !fromDate.isBlank()) {
            sql.append(" AND created_at >= ?");
            params.add(fromDate.trim() + " 00:00:00");
        } else {
            sql.append(" AND created_at >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)");
        }
        if (toDate != null && !toDate.isBlank()) {
            sql.append(" AND created_at <= ?");
            params.add(toDate.trim() + " 23:59:59");
        }
        sql.append(" GROUP BY DATE(created_at) ORDER BY orderDate ASC");

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("date", rs.getDate("orderDate").toString());
                    map.put("orderCount", rs.getInt("orderCount"));
                    map.put("revenue", rs.getDouble("revenue"));
                    list.add(map);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> getWeeklyRevenue(int weeksLimit) {
        List<Map<String, Object>> list = new ArrayList<>();
        int limit = (weeksLimit > 0) ? weeksLimit : 8;

        String sql = "SELECT YEARWEEK(created_at, 1) as yw, DATE(MIN(created_at)) as weekStart, " +
                "COUNT(*) as orderCount, " +
                "COALESCE(SUM(CASE WHEN LOWER(status) = 'paid' THEN total ELSE 0 END), 0) as revenue " +
                "FROM orders " +
                "GROUP BY yw " +
                "ORDER BY yw DESC " +
                "LIMIT ?";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("yearWeek", rs.getInt("yw"));
                    map.put("weekStart", rs.getDate("weekStart") != null ? rs.getDate("weekStart").toString() : "");
                    map.put("orderCount", rs.getInt("orderCount"));
                    map.put("revenue", rs.getDouble("revenue"));
                    list.add(map);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        Collections.reverse(list); // chronological
        return list;
    }

    @Override
    public List<Map<String, Object>> getMonthlyRevenue(int monthsLimit) {
        List<Map<String, Object>> list = new ArrayList<>();
        int limit = (monthsLimit > 0) ? monthsLimit : 12;

        String sql = "SELECT DATE_FORMAT(created_at, '%Y-%m') as monthLabel, " +
                "COUNT(*) as orderCount, " +
                "COALESCE(SUM(CASE WHEN LOWER(status) = 'paid' THEN total ELSE 0 END), 0) as revenue " +
                "FROM orders " +
                "GROUP BY monthLabel " +
                "ORDER BY monthLabel DESC " +
                "LIMIT ?";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("month", rs.getString("monthLabel"));
                    map.put("orderCount", rs.getInt("orderCount"));
                    map.put("revenue", rs.getDouble("revenue"));
                    list.add(map);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        Collections.reverse(list); // chronological
        return list;
    }

    @Override
    public List<Map<String, Object>> getYearlyRevenue(int yearsLimit) {
        List<Map<String, Object>> list = new ArrayList<>();
        int limit = (yearsLimit > 0) ? yearsLimit : 10;

        String sql = "SELECT DATE_FORMAT(created_at, '%Y') as yearLabel, " +
                "COUNT(*) as orderCount, " +
                "COALESCE(SUM(CASE WHEN LOWER(status) = 'paid' THEN total ELSE 0 END), 0) as revenue " +
                "FROM orders " +
                "GROUP BY yearLabel " +
                "ORDER BY yearLabel DESC " +
                "LIMIT ?";

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("year", rs.getString("yearLabel"));
                    map.put("orderCount", rs.getInt("orderCount"));
                    map.put("revenue", rs.getDouble("revenue"));
                    list.add(map);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        Collections.reverse(list); // chronological
        return list;
    }

    @Override
    public List<Map<String, Object>> getTopProducts(String fromDate, String toDate, int limit) {
        List<Map<String, Object>> list = new ArrayList<>();
        int max = (limit > 0) ? limit : 10;
        StringBuilder sql = new StringBuilder(
                "SELECT od.productId, od.productName, " +
                "       SUM(od.productQuantity) as totalQuantity, " +
                "       SUM(od.productQuantity * od.price) as totalSales, " +
                "       (SELECT image_path FROM product_images WHERE product_id = od.productId LIMIT 1) as image " +
                "FROM orderdetails od " +
                "JOIN orders o ON od.orderId = o.id " +
                "WHERE 1=1 ");

        List<String> params = new ArrayList<>();
        if (fromDate != null && !fromDate.isBlank()) {
            sql.append(" AND o.created_at >= ?");
            params.add(fromDate.trim() + " 00:00:00");
        }
        if (toDate != null && !toDate.isBlank()) {
            sql.append(" AND o.created_at <= ?");
            params.add(toDate.trim() + " 23:59:59");
        }
        sql.append(" GROUP BY od.productId, od.productName ORDER BY totalQuantity DESC LIMIT ?");

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int idx = 1;
            for (String p : params) {
                ps.setString(idx++, p);
            }
            ps.setInt(idx, max);

            try (ResultSet rs = ps.executeQuery()) {
                int rank = 1;
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("rank", rank++);
                    map.put("productId", rs.getInt("productId"));
                    map.put("productName", rs.getString("productName"));
                    map.put("totalQuantity", rs.getInt("totalQuantity"));
                    map.put("totalSales", rs.getDouble("totalSales"));
                    map.put("image", rs.getString("image"));
                    list.add(map);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> getHotelStatistics(String fromDate, String toDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT h.id as hotelId, h.name as hotelName, h.address as hotelAddress, " +
                "       COUNT(o.id) as orderCount, " +
                "       COALESCE(SUM(CASE WHEN LOWER(o.status) = 'paid' THEN o.total ELSE 0 END), 0) as totalRevenue " +
                "FROM hotels h " +
                "LEFT JOIN address a ON h.id = a.hotel_id " +
                "LEFT JOIN orders o ON a.id = o.addressid ");

        List<String> params = new ArrayList<>();
        if (fromDate != null && !fromDate.isBlank()) {
            sql.append(" AND o.created_at >= ?");
            params.add(fromDate.trim() + " 00:00:00");
        }
        if (toDate != null && !toDate.isBlank()) {
            sql.append(" AND o.created_at <= ?");
            params.add(toDate.trim() + " 23:59:59");
        }
        sql.append(" GROUP BY h.id, h.name, h.address ORDER BY totalRevenue DESC");

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("hotelId", rs.getInt("hotelId"));
                    map.put("hotelName", rs.getString("hotelName"));
                    map.put("hotelAddress", rs.getString("hotelAddress"));
                    map.put("orderCount", rs.getInt("orderCount"));
                    map.put("totalRevenue", rs.getDouble("totalRevenue"));
                    list.add(map);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> getOrderStatusDistribution(String fromDate, String toDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT deliveryStatus, COUNT(*) as count, COALESCE(SUM(total), 0) as totalAmount " +
                "FROM orders WHERE 1=1 ");

        List<String> params = new ArrayList<>();
        if (fromDate != null && !fromDate.isBlank()) {
            sql.append(" AND created_at >= ?");
            params.add(fromDate.trim() + " 00:00:00");
        }
        if (toDate != null && !toDate.isBlank()) {
            sql.append(" AND created_at <= ?");
            params.add(toDate.trim() + " 23:59:59");
        }
        sql.append(" GROUP BY deliveryStatus ORDER BY count DESC");

        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    String status = rs.getString("deliveryStatus");
                    map.put("status", status != null ? status : "pending");
                    map.put("count", rs.getInt("count"));
                    map.put("totalAmount", rs.getDouble("totalAmount"));
                    list.add(map);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
