package com.example.BEDACS3.controller;

import com.example.BEDACS3.Repository.OrderRepository;
import com.example.BEDACS3.Repository.impl.UserRepositoryImpl;
import com.example.BEDACS3.Service.model.order.OrderDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/staff")
public class StaffController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepositoryImpl userRepository;

    @Autowired
    private com.example.BEDACS3.Repository.impl.NotificationRepositoryImpl notificationRepository;

    // GET dashboard metrics for current staff
    @GetMapping("/dashboard/metrics")
    public ResponseEntity<?> getDashboardMetrics() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String email = auth.getName();
            int staffId = userRepository.findByEmail(email).getId();
            Map<String, Object> metrics = orderRepository.getStaffDashboardMetrics(staffId);
            return ResponseEntity.ok(metrics);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    // GET list of orders claimed by current staff
    @GetMapping("/orders/my-orders")
    public ResponseEntity<?> getMyClaimedOrders() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String email = auth.getName();
            int staffId = userRepository.findByEmail(email).getId();
            List<OrderDTO> orders = orderRepository.findOrdersByStaff(staffId);
            return ResponseEntity.ok(orders);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    // GET list of orders by status (default CONFIRMED for staff to pick up)
    @GetMapping("/orders")
    public ResponseEntity<?> getOrdersByStatus(
            @RequestParam(value = "status", defaultValue = "confirmed") String status) {
        try {
            List<OrderDTO> orders = orderRepository.findOrdersByStatus(status);
            return ResponseEntity.ok(orders);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    // POST staff claims an order (sets staffId = current user, status = PREPARING)
    @PostMapping("/orders/{id}/claim")
    public ResponseEntity<?> claimOrder(@PathVariable int id) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String email = auth.getName();
            int staffId = userRepository.findByEmail(email).getId();

            boolean success = orderRepository.claimOrder(id, staffId);
            if (success) {
                OrderDTO updated = orderRepository.findOrderDetailById(id);
                if (updated != null && updated.getUserId() > 0) {
                    notificationRepository.insertNotification(
                            updated.getUserId(),
                            "Order in Preparation",
                            "Your order is currently being prepared."
                    );
                }
                return ResponseEntity.ok(Map.of("success", true, "message", "Order claimed, status changed to PREPARING", "order", updated != null ? updated : id));
            } else {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Unable to claim order (may already be claimed or not in CONFIRMED/PENDING status)"));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    // PUT update delivery status of an order the staff has claimed with transition validation
    @PutMapping("/orders/{id}/status")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable int id,
            @RequestBody Map<String, String> body) {
        try {
            String newStatus = body.get("status"); // e.g. "delivering", "delivered_to_reception", "completed"
            if (newStatus == null || newStatus.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Status is required"));
            }

            OrderDTO currentOrder = orderRepository.findOrderDetailById(id);
            if (currentOrder == null) {
                return ResponseEntity.notFound().build();
            }

            String currentStatus = currentOrder.getDeliveryStatusStr();
            if (!isValidTransition(currentStatus, newStatus)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Invalid status transition from " + currentStatus + " to " + newStatus
                ));
            }

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String email = auth.getName();
            int staffId = userRepository.findByEmail(email).getId();

            boolean success = orderRepository.updateOrderDeliveryStatus(id, staffId, newStatus);
            if (success) {
                OrderDTO updated = orderRepository.findOrderDetailById(id);
                if (updated != null && updated.getUserId() > 0 && (currentStatus == null || !currentStatus.equalsIgnoreCase(newStatus))) {
                    String notiTitle = null;
                    String notiMsg = null;
                    String s = newStatus.toLowerCase().trim();
                    if (s.equals("confirmed")) {
                        notiTitle = "Order Confirmed";
                        notiMsg = "Your order has been confirmed and is now being processed.";
                    } else if (s.equals("preparing")) {
                        notiTitle = "Order in Preparation";
                        notiMsg = "Your order is currently being prepared.";
                    } else if (s.equals("delivering")) {
                        notiTitle = "Order on the Way";
                        notiMsg = "Your order is on the way to your room.";
                    } else if (s.equals("completed") || s.equals("delivered_to_reception")) {
                        notiTitle = "Order Completed";
                        notiMsg = "Your order has been completed successfully.";
                    }
                    if (notiTitle != null && notiMsg != null) {
                        notificationRepository.insertNotification(
                                updated.getUserId(),
                                notiTitle,
                                notiMsg
                        );
                    }
                }
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", "Status updated to: " + newStatus,
                        "order", updated != null ? updated : id
                ));
            } else {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Unable to update order"));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    private boolean isValidTransition(String current, String next) {
        if (current == null || current.isBlank()) current = "pending";
        current = current.toLowerCase().trim();
        next = next.toLowerCase().trim();
        if (current.equals(next)) return true;
        switch (current) {
            case "pending":
                return next.equals("confirmed") || next.equals("preparing");
            case "confirmed":
                return next.equals("preparing");
            case "preparing":
                return next.equals("delivering");
            case "delivering":
                return next.equals("delivered_to_reception") || next.equals("completed");
            case "delivered_to_reception":
                return next.equals("completed");
            case "completed":
            default:
                return false;
        }
    }

    // GET order detail (no userId check - staff can view any order)
    @GetMapping("/orders/{id}")
    public ResponseEntity<?> getOrderDetail(@PathVariable int id) {
        try {
            OrderDTO order = orderRepository.findOrderDetailById(id);
            if (order == null) return ResponseEntity.notFound().build();
            return ResponseEntity.ok(order);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }
}
