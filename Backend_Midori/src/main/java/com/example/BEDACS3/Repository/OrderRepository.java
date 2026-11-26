package com.example.BEDACS3.Repository;

import com.example.BEDACS3.Service.model.order.OrderDTO;
import com.example.BEDACS3.Service.model.order.OrderItemDTO;

import java.util.List;

public interface OrderRepository {
    List<OrderDTO> findOrdersByUserAndStatus(String email, int status);
    List<OrderItemDTO> findOrderItemsByOrderId(int orderId);
    boolean placeOrder(int userId, int addressId, double totalAmount, String paymentMethod, java.util.List<com.example.BEDACS3.Service.model.cart.CartItemRequest> items);

    // Staff-specific methods
    List<OrderDTO> findOrdersByStatus(String deliveryStatus);
    List<OrderDTO> findOrdersByStaff(int staffId);
    java.util.Map<String, Object> getStaffDashboardMetrics(int staffId);
    boolean claimOrder(int orderId, int staffId);
    boolean updateOrderDeliveryStatus(int orderId, int staffId, String newStatus);
    OrderDTO findOrderDetailById(int orderId);
}
