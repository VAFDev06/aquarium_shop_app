# LUỒNG THỰC THI 09: CÁC TÍNH NĂNG MỞ RỘNG (WEBSOCKET STOMP CHAT REAL-TIME, ĐÁNH GIÁ SẢN PHẨM & THÔNG BÁO)

> **Phạm vi phân tích:** Luồng hoạt động của 2 tính năng nghiệp vụ nâng cao trong dự án:
> 1. **Chat trực tiếp thời gian thực (Real-time WebSocket STOMP):** Giao thức WebSocket kết hợp STOMP Broker hai chiều giữa Khách hàng và Quản trị viên/Nhân viên, tự động kết nối lại (Auto-reconnect with Exponential Backoff), lưu trữ tin nhắn vào bảng `messages` và phát sóng tức thì qua `/topic/chat/{userId}_{adminId}` và `/topic/admin/conversations`.
> 2. **Đánh giá sản phẩm kèm tải lên tối đa 5 ảnh (Verified Purchase Reviews):** Cơ chế chống đánh giá ảo với 6 tầng xác thực (Đơn hàng phải hoàn tất, sản phẩm phải thuộc đơn hàng, không đánh giá trùng lặp), lưu ảnh vào đĩa máy chủ và lưu danh sách ảnh ngăn cách bởi dấu phẩy vào bảng `reviews`.
> **Mã nguồn khảo sát:**
> - Android WebSocket: [`SocketManager.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/network/SocketManager.kt), [`ChatActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/chat/ChatActivity.kt)
> - Backend WebSocket & Chat: [`WebSocketConfig.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Config/WebSocketConfig.java), [`chatController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/ChatController.java), [`ChatServiceImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/impl/ChatServiceImpl.java)
> - Backend Review: [`ReviewApiController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/ReviewApiController.java), [`reviewRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/reviewRepositoryImpl.java)
> - Database Tables: `messages`, `reviews`, `orders`, `orderdetails`, `notifications`.

---

## Phần A — Thao tác khởi đầu

### 1. Bảng thao tác của người dùng

| Tính năng | Màn hình tiếp nhận | Sự kiện kích hoạt | Function đầu tiên | Điều kiện tiên quyết |
|---|---|---|---|---|
| **Mở Chat Trực tiếp** | Nút "Chat with Shop" / Menu | Bấm nút Chat | `SocketManager.connect(token)` -> `getHistory()` | Đã đăng nhập tài khoản |
| **Gửi tin nhắn Chat** | `ChatActivity` | Nhấn icon Gửi | `sendMessage()` -> HTTP POST `/api/chat/send` | Chuỗi tin nhắn không rỗng |
| **Gửi ảnh Chat** | `ChatActivity` | Chọn ảnh từ album | `uploadChatImage(file)` -> Gửi URL qua socket | Quyền truy cập ảnh |
| **Viết đánh giá sản phẩm**| Chi tiết đơn đã giao | Bấm nút "Write Review" | `addReview(...)` -> HTTP POST `/api/reviews/add` | Đơn hàng phải có `deliveryStatus = 'completed'` |

### 2. Khai báo sự kiện tiếp nhận thực tế

Tại [`ChatActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/chat/ChatActivity.kt):
```kotlin
// Khởi tạo kết nối STOMP và đăng ký nhận tin nhắn qua kênh riêng
SocketManager.connect(tokenManager.getAccessToken())
SocketManager.subscribe("/topic/chat/${currentUserId}_${adminId}") { messagePayload ->
    runOnUiThread {
        val chatMessage = Gson().fromJson(messagePayload, ChatDTO::class.java)
        chatAdapter.addMessage(chatMessage)
        binding.rvMessages.scrollToPosition(chatAdapter.itemCount - 1)
    }
}
```

---

## Phần B — Call Stack và thứ tự thực thi

### 1. Bảng chuỗi lời gọi hàm WebSocket Real-time Chat

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1** | `SocketManager.kt:40` | `SocketManager` | `connect(token)` | `ChatActivity.onCreate()` | Bắt tay WebSocket tại `ws://10.0.2.2:8081/ws-chat/websocket` |
| **2** | `WebSocketConfig.java:13` | `WebSocketConfig` | `registerStompEndpoints(...)` | Spring Boot STOMP Engine | Mở cổng tiếp nhận giao thức STOMP |
| **3** | `SocketManager.kt:111` | `SocketManager` | `subscribe(topic, onMessage)` | `ChatActivity` | Lắng nghe kênh `/topic/chat/{userId}_{adminId}` |
| **4** | `ChatActivity.kt` | `ChatActivity` | `btnSend.setOnClickListener` | Người dùng ấn gửi | Gửi HTTP POST `/api/chat/send` |
| **5** | `chatController.java:65` | `chatController` | `sendMessage(@RequestBody payload)` | Spring MVC | Lưu tin nhắn vào DB và lấy `latestMessage` |
| **6** | `chatController.java:86` | `SimpMessagingTemplate` | `convertAndSend(destination, msg)` | chatController | **Broadcast:** Bắn tin nhắn vào kênh topic tức thì |
| **7** | `SocketManager.kt:120` | `SocketManager` | Lambda `topicMessage -> onMessage(...)` | OkHttp WebSocket Thread | Nhận payload JSON thời gian thực (Zero latency) |
| **8** | `ChatActivity.kt` | `ChatActivity` | `runOnUiThread { chatAdapter.addMessage }` | Main UI Thread | Cập nhật bong bóng chat lên màn hình |

---

## Phần C — Giải thích Code chi tiết theo từng khối lệnh

---

### 1. Kiến trúc WebSocket STOMP Broker hai chiều

#### Phía Backend: Cấu hình STOMP Endpoints và Message Broker
Tại [`WebSocketConfig.java:11-27`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Config/WebSocketConfig.java#L11-L27):
```java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Cổng WebSocket trực tiếp dành cho Client Android qua thư viện Stomp
        registry.addEndpoint("/ws-chat").setAllowedOriginPatterns("*");
        // Hỗ trợ dự phòng SockJS nếu trình duyệt không hỗ trợ WebSocket thuần
        registry.addEndpoint("/ws-chat").setAllowedOriginPatterns("*").withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Tiền tố cho các kênh (topics) mà client sẽ "lắng nghe" (subscribe)
        registry.enableSimpleBroker("/topic");
        // Tiền tố cho các lệnh gửi từ client lên server
        registry.setApplicationDestinationPrefixes("/app");
    }
}
```

#### Phía Backend: Lưu DB và Phát sóng đa kênh (Multi-topic Broadcasting)
Tại [`chatController.java:65-93`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/ChatController.java#L65-L93):
```java
@PostMapping("/send")
public ResponseEntity<ChatDTO> sendMessage(@RequestBody Map<String, Object> payload) {
    int currentUserId = getCurrentUserId();
    int userId = currentUserId;
    int senderId = currentUserId;
    int adminId = (payload.get("adminId") instanceof Number) ? ((Number) payload.get("adminId")).intValue() : chatService.getDefaultAdminId();
    String message = (String) payload.get("message");
    String messageType = (String) payload.getOrDefault("messageType", "text");

    // 1. Lưu tin nhắn vào bảng messages trong Database
    chatService.processAndSaveMessage(userId, adminId, senderId, message, messageType);

    List<ChatDTO> history = chatService.getChatHistory(userId, adminId);
    ChatDTO latestMessage = history.get(history.size() - 1);

    // 2. BẮN TIN NHẮN TỨC THÌ (REAL-TIME BROADCAST):
    // Kênh 1: Kênh riêng của cuộc hội thoại giữa User và Admin cụ thể
    String destination = "/topic/chat/" + userId + "_" + adminId;
    messagingTemplate.convertAndSend(destination, latestMessage);

    // Kênh 2: Kênh toàn cục của User để cả Admin và Staff đều nhận được
    messagingTemplate.convertAndSend("/topic/chat/" + userId, latestMessage);

    // Kênh 3: Kênh danh sách hội thoại của trang Admin để cập nhật tin nhắn xem trước và số tin chưa đọc
    messagingTemplate.convertAndSend("/topic/admin/conversations", latestMessage);

    return ResponseEntity.ok(latestMessage);
}
```

#### Phía Android: Tự động kết nối lại thông minh (Exponential Backoff Reconnect)
Tại [`SocketManager.kt:61-107`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/network/SocketManager.kt#L61-L107):
```kotlin
val lifecycleDisposable = stompClient!!.lifecycle().subscribe({ event ->
    when (event.type) {
        LifecycleEvent.Type.OPENED -> {
            reconnectAttempts = 0 // Kết nối thành công -> reset bộ đếm lần thử
            _connectionState.postValue(SocketState.CONNECTED)
        }
        LifecycleEvent.Type.CLOSED, LifecycleEvent.Type.ERROR -> {
            _connectionState.postValue(SocketState.DISCONNECTED)
            scheduleReconnect() // Mất mạng -> kích hoạt thuật toán tự kết nối lại
        }
        else -> {}
    }
})

private fun scheduleReconnect() {
    if (!autoReconnect) return
    reconnectAttempts++
    // Thuật toán Backoff: 2s, 4s, 6s, 8s... tối đa 10s để không làm nghẽn CPU và tiết kiệm pin
    val delay = (reconnectAttempts * 2000L).coerceAtMost(MAX_RECONNECT_DELAY_MS)
    reconnectHandler.postDelayed({
        if (autoReconnect && _connectionState.value != SocketState.CONNECTED) {
            connect(currentToken)
        }
    }, delay)
}
```

---

### 2. Luồng Đánh giá sản phẩm kèm tải lên tối đa 5 ảnh (Verified Reviews)

Để ngăn chặn việc người dùng đánh giá ảo sản phẩm chưa từng mua, Backend triển khai **Quy trình thẩm định 6 bước nghiêm ngặt**:

Tại [`ReviewApiController.java:57-140`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/ReviewApiController.java#L57-L140):
```java
// 1. Xác thực tài khoản đăng nhập từ token JWT
int userId = userRepo.findByEmail(SecurityContextHolder.getContext().getAuthentication().getName()).getId();

// 2. Kiểm tra thang điểm hợp lệ từ 1 đến 5 sao
if (rating < 1 || rating > 5) {
    return ResponseEntity.badRequest().body("Rating must be between 1 and 5 stars.");
}

// 3. Kiểm tra đơn hàng: Đơn phải tồn tại, thuộc quyền sở hữu của user, và ĐÃ HOÀN TẤT GIAO HÀNG
String orderSql = "SELECT userId, deliveryStatus, status FROM orders WHERE id = ?";
// ... kiểm tra orderUserId == userId và deliveryStatus IN ('completed', 'delivered')
if (!isCompleted) {
    return ResponseEntity.badRequest().body("You can only review products from completed orders.");
}

// 4. Kiểm tra sản phẩm có thực sự nằm trong đơn hàng đó không
String detailSql = "SELECT COUNT(*) FROM orderdetails WHERE orderId = ? AND productId = ?";
// ... nếu không có -> Báo lỗi: "This product was not purchased in order #X."

// 5. Chống spam: Mỗi sản phẩm trong một đơn hàng chỉ được phép đánh giá DUY NHẤT 1 LẦN
if (reviewRepo.hasReviewed(userId, productId, orderId)) {
    return ResponseEntity.badRequest().body("You have already reviewed this product for this order!");
}

// 6. Lưu tối đa 5 file ảnh vật lý và gom thành chuỗi ngăn cách bởi dấu phẩy
List<String> savedNames = new ArrayList<>();
if (imageFiles != null) {
    for (MultipartFile f : imageFiles) {
        if (f != null && !f.isEmpty() && savedNames.size() < 5) {
            savedNames.add(saveUploadedImage(f));
        }
    }
}
String finalImageNames = savedNames.isEmpty() ? null : String.join(",", savedNames);

// Lưu vào bảng reviews
reviewRepo.insertReview(userId, productId, orderId, rating, comment, finalImageNames);
```

---

## Phần D — Truy vết dữ liệu qua các bước

| Vị trí | Luồng Chat Real-time | Luồng Đánh giá sản phẩm (Review) |
|---|---|---|
| **Dữ liệu đầu vào** | `{"message": "Chào shop!", "adminId": 1}` | `productId=12, orderId=85, rating=5, comment="Cá rất khỏe", images` |
| **Giao thức mạng** | WebSocket STOMP (`/ws-chat`) & HTTP REST | HTTP POST `/api/reviews/add` (`multipart/form-data`) |
| **Thẩm định an toàn**| JWT Header trong STOMP Connect | 6 bước: Đơn đã giao, đúng người mua, đúng món, không lặp lại |
| **Xử lý ảnh** | Lưu vào đĩa `uploads/` | Lưu tối đa 5 ảnh, gom chuỗi `"img1.jpg,img2.jpg"` |
| **Bảng Database** | `messages (user_id, admin_id, sender_id, message, is_read)` | `reviews (userId, productId, orderId, rating, comment, image)` |
| **Cập nhật giao diện**| Phát sóng tới `/topic/chat/{userId}_{adminId}` -> Bong bóng chat nảy ngay tức thì | Đánh giá xuất hiện tại `ProductDetailFragment`, điểm sao trung bình được cập nhật |

---

## Phần E — Xử lý Database

| Thao tác | Bảng tác động | Câu lệnh SQL thực tế trong mã nguồn |
|---|---|---|
| **Lưu tin nhắn** | `messages` | `INSERT INTO messages (user_id, admin_id, sender_id, message, message_type, is_read, created_at) VALUES (?, ?, ?, ?, ?, 0, NOW())` |
| **Đếm tin chưa đọc**| `messages` | `SELECT COUNT(*) FROM messages WHERE user_id = ? AND sender_id != ? AND is_read = 0` |
| **Đánh dấu đã đọc** | `messages` | `UPDATE messages SET is_read = 1 WHERE user_id = ? AND admin_id = ? AND sender_id != ?` |
| **Kiểm tra đã đánh giá**| `reviews` | `SELECT COUNT(*) FROM reviews WHERE userId = ? AND productId = ? AND orderId = ?` |
| **Lưu đánh giá** | `reviews` | `INSERT INTO reviews (userId, productId, orderId, rating, comment, image, created_at) VALUES (?, ?, ?, ?, ?, ?, NOW())` |

---

## Phần F — Sơ đồ luồng hoạt động WebSocket Real-time Chat

```mermaid
sequenceDiagram
    autonumber
    actor Customer as Khách hàng (App)
    participant Socket as SocketManager
    participant Controller as chatController
    participant Template as SimpMessagingTemplate
    actor Admin as Quản trị viên (Admin App)

    Note over Customer, Admin: Giai đoạn 1: Kết nối & Đăng ký Kênh
    Customer->>Socket: connect(JWT)
    Socket->>Controller: WebSocket Handshake (/ws-chat/websocket)
    Controller-->>Socket: STOMP Connected
    Customer->>Socket: subscribe("/topic/chat/5_1")
    Admin->>Socket: subscribe("/topic/chat/5_1") & subscribe("/topic/admin/conversations")

    Note over Customer, Admin: Giai đoạn 2: Gửi tin nhắn và Phát sóng Real-time
    Customer->>Controller: POST /api/chat/send {message: "Cá Koi có bảo hành không ạ?", adminId: 1}
    Controller->>Controller: Lưu tin nhắn vào bảng messages
    Controller->>Template: convertAndSend("/topic/chat/5_1", latestMessage)
    Template-->>Customer: Nhận tin nhắn qua Socket -> Hiện bong bóng phải
    Template-->>Admin: Nhận tin nhắn qua Socket -> Hiện bong bóng trái (Real-time!)
    Controller->>Template: convertAndSend("/topic/admin/conversations", latestMessage)
    Template-->>Admin: Danh sách hội thoại nhảy lên đầu, số tin chưa đọc +1!
```

---

## Phần G — Nhánh lỗi và trường hợp ngoại lệ

| Tình huống ngoại lệ | Điều kiện kích hoạt | Vị trí xử lý trong mã nguồn | Hành vi hệ thống |
|---|---|---|---|
| **Mất kết nối mạng khi đang chat** | Điện thoại mất Wifi/4G | `SocketManager.kt:68` | Bắt `CLOSED/ERROR`, kích hoạt `scheduleReconnect()` thử lại sau 2s, 4s, 6s... |
| **Đánh giá đơn hàng chưa giao** | `deliveryStatus != 'completed'` | `ReviewApiController.java:92` | HTTP 400: `"You can only review products from completed orders."` |
| **Đánh giá món không có trong đơn**| `COUNT(*) WHERE orderId=? AND productId=? == 0` | `ReviewApiController.java:105` | HTTP 400: `"This product was not purchased in order #X."` |
| **Cố tình đánh giá lần 2** | `hasReviewed() == true` | `ReviewApiController.java:113` | HTTP 400: `"You have already reviewed this product for this order!"` |
| **Đánh giá ngoài khoảng 1-5 sao** | `rating < 1` hoặc `rating > 5` | `ReviewApiController.java:65` | HTTP 400: `"Rating must be between 1 and 5 stars."` |

---

## Phần H — Tóm tắt cách tự lần code và câu hỏi phản biện

### 1. Vị trí đặt Breakpoint khi kiểm tra
1. **Điểm dừng 1 (Bắt sự kiện WebSocket Android):** Đặt breakpoint tại [`SocketManager.kt:121`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/network/SocketManager.kt#L121) trong callback của hàm `subscribe`. Khi gửi 1 tin nhắn từ Admin, quan sát chuỗi JSON bay về điện thoại qua giao thức socket mà không cần F5 hay reload.
2. **Điểm dừng 2 (Phát sóng Backend):** Đặt breakpoint tại [`chatController.java:86`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/ChatController.java#L86) (`messagingTemplate.convertAndSend`).
3. **Điểm dừng 3 (Kiểm tra chống đánh giá ảo):** Đặt breakpoint tại [`ReviewApiController.java:86`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/ReviewApiController.java#L86) để kiểm tra biến `isCompleted` khi khách gửi đánh giá.

### 2. Câu hỏi phản biện đồ án thường gặp
- **Hỏi:** *"Tại sao chức năng Chat lại kết hợp cả HTTP POST (/api/chat/send) và WebSocket STOMP thay vì chỉ dùng một giao thức?"*
  - **Trả lời:** Đây là mô hình kết hợp tối ưu:
    1. Gửi tin nhắn qua HTTP POST giúp tận dụng toàn bộ bộ lọc bảo mật Spring Security JWT đã có, dễ dàng upload file ảnh multipart, và nhận phản hồi xác nhận lưu database thành công (HTTP 200).
    2. Chiều đẩy tin nhắn ngược lại cho người nhận sử dụng WebSocket STOMP (`SimpMessagingTemplate.convertAndSend`). Nhờ đó, người nhận không cần phải liên tục gửi request thăm dò (Polling) gây tốn pin và nghẽn băng thông, mà tin nhắn sẽ được máy chủ đẩy xuống tức thì (Push notification zero latency).
- **Hỏi:** *"Làm thế nào để hệ thống ngăn chặn việc người dùng đánh giá ảo sản phẩm?"*
  - **Trả lời:** Trong `ReviewApiController.java`, hệ thống kiểm tra: (1) Đơn hàng `orderId` gửi lên phải thuộc về chính tài khoản đang đăng nhập; (2) Trạng thái đơn hàng phải là `completed` (đã giao thành công); (3) Sản phẩm `productId` phải có mặt trong bảng `orderdetails` của đơn hàng đó; (4) Kiểm tra `reviewRepo.hasReviewed(...)` để đảm bảo mỗi món trong đơn chỉ được đánh giá một lần duy nhất.
