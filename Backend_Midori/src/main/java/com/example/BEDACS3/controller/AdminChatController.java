package com.example.BEDACS3.controller;

import com.example.BEDACS3.Repository.UserRepository;
import com.example.BEDACS3.Repository.entity.UserEntity;
import com.example.BEDACS3.Service.ChatService;
import com.example.BEDACS3.Service.model.chat.ChatDTO;
import com.example.BEDACS3.Service.model.chat.ConversationDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/chat")
@CrossOrigin("*")
public class AdminChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private UserRepository userRepository;

    private Integer getAuthenticatedStaffOrAdminId() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                String email = auth.getName();
                UserEntity user = userRepository.findByEmail(email);
                // Only ADMIN (1) or STAFF (2) may access support chat management
                if (user != null && (user.getRoleid() == 1 || user.getRoleid() == 2)) {
                    return user.getId();
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * GET /api/admin/chat/conversations
     * Returns list of all conversations with users for admin/staff
     */
    @GetMapping("/conversations")
    public ResponseEntity<?> getConversations() {
        Integer adminId = getAuthenticatedStaffOrAdminId();
        if (adminId == null) {
            return ResponseEntity.status(403).body(Map.of("success", false, "message", "Forbidden: Admin or Staff authentication required"));
        }

        List<ConversationDTO> conversations = chatService.getAdminConversations(adminId);
        return ResponseEntity.ok(conversations);
    }

    /**
     * GET /api/admin/chat/history?userId=42
     * Returns message history of a specific user with the admin
     */
    @GetMapping("/history")
    public ResponseEntity<?> getHistory(
            @RequestParam int userId,
            @RequestParam(required = false, defaultValue = "-1") int adminId) {

        Integer currentAdminId = getAuthenticatedStaffOrAdminId();
        if (currentAdminId == null) {
            return ResponseEntity.status(403).body(Map.of("success", false, "message", "Forbidden: Admin or Staff authentication required"));
        }
        if (adminId <= 0) {
            adminId = currentAdminId;
        }

        List<ChatDTO> history = chatService.getChatHistory(userId, adminId);
        return ResponseEntity.ok(history);
    }

    /**
     * POST /api/admin/chat/send
     * Admin/Staff sends a message to a user
     */
    @PostMapping("/send")
    public ResponseEntity<?> sendMessage(@RequestBody Map<String, Object> payload) {
        Integer currentAdminId = getAuthenticatedStaffOrAdminId();
        if (currentAdminId == null) {
            return ResponseEntity.status(403).body(Map.of("success", false, "message", "Forbidden: Admin or Staff authentication required"));
        }

        if (!(payload.get("userId") instanceof Number)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid userId"));
        }

        int userId = ((Number) payload.get("userId")).intValue();
        int adminId = currentAdminId;
        String message = payload.get("message") != null ? payload.get("message").toString() : "";
        String msgType = payload.getOrDefault("messageType", "text").toString();

        chatService.processAndSaveMessage(userId, adminId, adminId, message, msgType);

        List<ChatDTO> history = chatService.getChatHistory(userId, adminId);
        if (history.isEmpty()) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Failed to save chat message"));
        }
        ChatDTO latest = history.get(history.size() - 1);

        // Broadcast to WebSocket topics
        messagingTemplate.convertAndSend("/topic/chat/" + userId + "_" + adminId, latest);
        messagingTemplate.convertAndSend("/topic/chat/" + userId, latest);
        int defaultAdminId = chatService.getDefaultAdminId();
        if (adminId != defaultAdminId) {
            messagingTemplate.convertAndSend("/topic/chat/" + userId + "_" + defaultAdminId, latest);
        }
        messagingTemplate.convertAndSend("/topic/admin/conversations", latest);

        return ResponseEntity.ok(latest);
    }

    /**
     * PUT /api/admin/chat/mark-read?userId=42
     * Mark messages from user as read by admin/staff
     */
    @PutMapping("/mark-read")
    public ResponseEntity<?> markAsRead(@RequestParam int userId) {
        Integer currentAdminId = getAuthenticatedStaffOrAdminId();
        if (currentAdminId == null) {
            return ResponseEntity.status(403).body(Map.of("success", false, "message", "Forbidden"));
        }
        chatService.markAdminChatAsRead(userId, currentAdminId);
        return ResponseEntity.ok(Map.of("success", true));
    }
}
