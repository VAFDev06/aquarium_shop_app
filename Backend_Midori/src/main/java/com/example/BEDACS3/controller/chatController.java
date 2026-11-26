package com.example.BEDACS3.controller;

import com.example.BEDACS3.Config.FileStorageUtil;
import com.example.BEDACS3.Repository.UserRepository;
import com.example.BEDACS3.Repository.entity.BaseResponse;
import com.example.BEDACS3.Service.ChatService;
import com.example.BEDACS3.Service.model.chat.ChatDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin("*")
public class chatController {
    @Autowired
    private ChatService chatService;
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private UserRepository userRepository;

    private int getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();
        return userRepository.findByEmail(email).getId();
    }

    @GetMapping("/admin")
    public ResponseEntity<?> getDefaultAdmin() {
        try {
            int adminId = chatService.getDefaultAdminId();
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("adminId", adminId);
            map.put("name", "Midori Shop");
            map.put("avatar", null);
            return ResponseEntity.ok(map);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("adminId", 1, "name", "Midori Shop"));
        }
    }

    @GetMapping("/history")
    public ResponseEntity<List<ChatDTO>> getHistory(@RequestParam(value = "adminId", required = false, defaultValue = "-1") int adminId) {
        int userId = getCurrentUserId();
        if (adminId <= 0) {
            adminId = chatService.getDefaultAdminId();
        }
        List<ChatDTO> history = chatService.getChatHistory(userId, adminId);
        return ResponseEntity.ok(history);
    }

    @PostMapping("/send")
    public ResponseEntity<ChatDTO> sendMessage(@RequestBody Map<String, Object> payload) {
        int currentUserId = getCurrentUserId();
        int userId = currentUserId;
        int senderId = currentUserId;

        int adminId;
        if (payload.get("adminId") instanceof Number) {
            adminId = ((Number) payload.get("adminId")).intValue();
        } else {
            adminId = chatService.getDefaultAdminId();
        }
        String message = (String) payload.get("message");
        String messageType = (String) payload.getOrDefault("messageType", "text");

        chatService.processAndSaveMessage(userId, adminId, senderId, message, messageType);

        List<ChatDTO> history = chatService.getChatHistory(userId, adminId);
        if (history.isEmpty()) {
            return ResponseEntity.internalServerError().build();
        }
        ChatDTO latestMessage = history.get(history.size() - 1);

        // Broadcast to user-admin conversation topic
        String destination = "/topic/chat/" + userId + "_" + adminId;
        messagingTemplate.convertAndSend(destination, latestMessage);
        // Also broadcast to universal topic so both Admin and Staff can listen
        messagingTemplate.convertAndSend("/topic/chat/" + userId, latestMessage);

        // Also broadcast to admin conversations list topic so Admin/Staff UI refreshes in real-time
        messagingTemplate.convertAndSend("/topic/admin/conversations", latestMessage);

        return ResponseEntity.ok(latestMessage);
    }


    @GetMapping("/unread-count")
    public ResponseEntity<Integer> getUnreadMessageCount() {
        try {
            // Lấy ID người dùng từ Token bảo mật
            int userId = getCurrentUserId();

            // Gọi Service để đếm
            int count = chatService.getUnreadMessageCount(userId);

            return ResponseEntity.ok(count);
        } catch (Exception e) {
            // Nếu có lỗi (ví dụ chưa đăng nhập), trả về 0 để ẩn huy hiệu
            return ResponseEntity.badRequest().body(0);
        }
    }

    @PutMapping("/mark-read")
    public ResponseEntity<?> markAsRead(@RequestParam int adminId) {
        try {
            int userId = getCurrentUserId();
            chatService.markChatAsRead(userId, adminId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/upload-image")
    public BaseResponse uploadChatImage(@RequestParam("image") MultipartFile file) {
        try {
            String fileName = FileStorageUtil.saveImage(file);
            return new BaseResponse(true, fileName);
        } catch (Exception e) {
            return new BaseResponse(false, "Error when saving photo: " + e.getMessage());
        }
    }

}
