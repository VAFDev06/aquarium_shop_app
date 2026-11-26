# 11 — CÁC NGHIỆP VỤ BỔ TRỢ (REALTIME CHAT, THÔNG BÁO, BLOG VÀ THỐNG KÊ DOANH THU)

---

## 1. Nghiệp vụ Chat Hỗ trợ Trực tuyến qua WebSocket STOMP (Realtime Support Chat)

Bên cạnh chatbot AI tự động, khách hàng có thể trò chuyện trực tiếp 1-1 với nhân viên chăm sóc khách hàng của Midori Mart.

### A. Kiến trúc kết nối WebSocket STOMP
- **Endpoint kết nối**: `ws://10.0.2.2:8081/ws-chat/websocket`
- **Kênh lắng nghe (Subscribe Topics)**:
  - Phía Khách hàng: `/topic/messages/{userId}`
  - Phía Quản trị viên: `/topic/admin/messages`
- **Đích gửi tin (Destination)**: `/app/chat.sendMessage`

### B. Quy trình gửi và nhận tin nhắn thời gian thực:
```mermaid
sequenceDiagram
    autonumber
    actor Customer as Khách hàng
    participant ClientSocket as SocketManager (Android)
    participant Broker as Spring WebSocket Broker
    participant ChatCtrl as chatController / AdminChatController
    participant AdminSocket as Admin Client
    actor Admin as Quản trị viên

    Customer->>ChatCtrl: POST /api/chat/send {"message": "Giao thêm đá lạnh giúp tôi"}
    ChatCtrl->>ChatCtrl: Lưu tin nhắn vào bảng messages & cập nhật bảng conversations
    ChatCtrl->>Broker: messagingTemplate.convertAndSend("/topic/admin/messages", chatDTO)
    Broker-->>AdminSocket: Đẩy tin nhắn tức thời qua WebSocket
    AdminSocket-->>Admin: Màn hình Admin rung/nảy tin nhắn mới

    Admin->>ChatCtrl: POST /api/admin/chat/send {"userId": 48, "message": "Dạ vâng, nhân viên đang mang lên ạ"}
    ChatCtrl->>Broker: messagingTemplate.convertAndSend("/topic/messages/48", chatDTO)
    Broker-->>ClientSocket: Đẩy tin nhắn tức thời về điện thoại khách
    ClientSocket-->>Customer: Hiển thị bóng chat phản hồi của Admin
```

---

## 2. Hệ thống Thông báo Trong Ứng dụng (In-App Notification)

- **Mục đích**: Lưu trữ nhật ký các sự kiện quan trọng để khách hàng tiện theo dõi lại lịch sử giao dịch.
- **Kích hoạt tự động (Triggers)**:
  1. Khi đặt hàng COD thành công -> Ghi thông báo: *"Order placed successfully 🛎️"*.
  2. Khi thanh toán ZaloPay được ngân hàng chấp nhận -> Ghi thông báo: *"ZaloPay payment successful 💸"*.
  3. Khi đơn hàng được giao tới cửa phòng -> Ghi thông báo: *"Your order has been delivered! Enjoy your meal 🍕"*.
- **Hiển thị**: Màn hình [`NotificationFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/notification/NotificationFragment.kt) hiển thị danh sách dạng thẻ có icon, tiêu đề và mốc thời gian rõ ràng.

---

## 3. Chuyên mục Tin tức & Cẩm nang Khách sạn (Blog System)

- **Khách hàng (`BlogFragment.kt`)**: Xem các bài viết hướng dẫn ăn vặt đêm khuya, các món đặc sản địa phương (Đà Nẵng), thông báo chương trình khuyến mãi của resort.
- **Quản trị viên (`AdminBlogManagementActivity.kt`)**:
  - Soạn bài viết mới: Tiêu đề, tóm tắt, nội dung chi tiết.
  - Tải ảnh bìa bài viết lên server (`POST /api/admin/blogs/upload-image`).
  - Sửa hoặc xóa các bài viết cũ.

---

## 4. Phân hệ Báo cáo Thống kê Doanh thu (Admin Business Intelligence)

Dành cho quản lý cấp cao theo dõi hiệu quả kinh doanh của siêu thị.
- **Giao diện**: [`AdminStatisticsActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/admin/AdminStatisticsActivity.kt)
- **Tầng Backend**: [`AdminStatisticsRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/AdminStatisticsRepositoryImpl.java) (hơn 500 dòng SQL phân tích chuyên sâu).

### Các báo cáo thống kê chính:
1. **Doanh thu theo giờ trong ngày (`/revenue/hourly`)**:
   - Sử dụng hàm MySQL: `HOUR(created_at)`.
   - Giúp quản lý phát hiện khung giờ vàng có nhiều khách đặt hàng nhất (thường từ 21h đêm đến 2h sáng tại các khách sạn).
2. **Doanh thu theo ngày, tuần, tháng, năm (`/revenue/daily`, `/monthly`, `/yearly`)**:
   - Sử dụng các hàm: `DATE(created_at)`, `WEEK(created_at)`, `MONTH(created_at)`, `YEAR(created_at)`.
   - Tính tổng doanh thu bằng `SUM(total)` kết hợp mệnh đề `GROUP BY`.
3. **Top 10 sản phẩm bán chạy nhất (`/top-products`)**:
   - Truy vấn kết nối giữa bảng `orderdetails` và `products`:
     ```sql
     SELECT od.productId, od.productName, SUM(od.productQuantity) as totalQuantity,
            SUM(od.price * od.productQuantity) as totalRevenue,
            (SELECT image_path FROM product_images WHERE product_id = od.productId LIMIT 1) as image
     FROM orderdetails od
     JOIN orders o ON od.orderId = o.id
     WHERE o.deliveryStatus = 'completed'
     GROUP BY od.productId, od.productName
     ORDER BY totalQuantity DESC
     LIMIT 10
     ```
   - Giúp người quản lý biết mặt hàng nào hút khách để chủ động nhập hàng về kho dự trữ.
4. **Phân bổ theo khách sạn đối tác (`/hotels`)**:
   - Thống kê xem khách sạn nào phát sinh nhiều đơn hàng nhất để tối ưu nhân sự trực tại khách sạn đó.
