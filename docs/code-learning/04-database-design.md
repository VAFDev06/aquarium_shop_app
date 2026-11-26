# 04 — THIẾT KẾ CƠ SỞ DỮ LIỆU MYSQL (SCHEMA & RELATIONS)

---

## 1. Sơ đồ quan hệ thực thể (Entity-Relationship Diagram)

Cơ sở dữ liệu `midorimart` gồm **16 bảng quan hệ** phản ánh đầy đủ mô hình chuỗi siêu thị tiện ích phục vụ phòng khách sạn:

```mermaid
erDiagram
    roles ||--o{ users : "defines role of"
    users ||--o{ address : "registers delivery location"
    hotels ||--o{ address : "guest stays at hotel"
    
    categories ||--o{ products : "contains"
    products ||--o{ product_images : "has multiple images"
    
    users ||--o{ cart : "owns cart items"
    products ||--o{ cart : "added to cart"
    
    users ||--o{ orders : "places order"
    address ||--o{ orders : "delivered to room"
    users ||--o{ orders : "staff assigned to (staff_id)"
    
    orders ||--o{ orderdetails : "contains line items"
    products ||--o{ orderdetails : "ordered product"
    
    users ||--o{ reviews : "writes review"
    products ||--o{ reviews : "reviewed product"
    orders ||--o{ reviews : "reviewed in order"
    
    users ||--o{ notifications : "receives alerts"
    
    users ||--o{ conversations : "participates in chat"
    conversations ||--o{ messages : "contains chat history"
    users ||--o{ messages : "sent by sender_id"
    
    categories_blog ||--o{ blogs : "groups articles"
```

---

## 2. Chi tiết 16 Bảng dữ liệu trong CSDL `midorimart`

### 1. Bảng `roles` (Vai trò người dùng)
- **Mục đích**: Định nghĩa các quyền hạn trong hệ thống.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã vai trò (1: `ROLE_ADMIN`, 2: `ROLE_STAFF`, 3: `ROLE_USER`).
  - `name` (VARCHAR(50)): Tên quyền.
  - `created_at`, `updated_at` (DATETIME): Dấu thời gian.

### 2. Bảng `users` (Tài khoản người dùng)
- **Mục đích**: Lưu trữ thông tin đăng nhập của Khách hàng, Nhân viên và Quản trị viên.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã người dùng duy nhất.
  - `name` (VARCHAR(100)): Họ và tên hiển thị.
  - `username` (VARCHAR(100)): Tên tài khoản (thường trùng email).
  - `email` (VARCHAR(100), UNIQUE): Địa chỉ email dùng để đăng nhập.
  - `password` (VARCHAR(255)): Mật khẩu đã được băm bằng thuật toán **BCrypt**.
  - `avatar` (VARCHAR(255)): Đường dẫn tệp ảnh đại diện trong thư mục `upload/`.
  - `numberPhone` (VARCHAR(15)): Số điện thoại liên hệ.
  - `roleid` (INT, FK -> `roles.id`): Khóa ngoại chỉ định vai trò tài khoản.
  - `active_status` (TINYINT DEFAULT 1): Trạng thái tài khoản (1: Đang hoạt động, 0: Đã bị Admin khóa).
  - `create_at`, `updated_at` (TIMESTAMP): Thời gian tạo và cập nhật.

### 3. Bảng `hotels` (Khách sạn & Resort đối tác)
- **Mục đích**: Quản lý danh sách các cơ sở lưu trú thuộc mạng lưới phục vụ của Midori Mart.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã khách sạn (Ví dụ 1: InterContinental, 2: Hyatt Regency).
  - `name` (VARCHAR(255)): Tên khách sạn/resort.
  - `address` (TEXT): Địa chỉ vật lý của khách sạn.
  - `logo` (VARCHAR(255)): Logo khách sạn.
  - `active_status` (TINYINT DEFAULT 1): Trạng thái mở cửa phục vụ.

### 4. Bảng `address` (Địa chỉ giao hàng tận phòng)
- **Mục đích**: Lưu thông tin phòng lưu trú của khách hàng để nhân viên mang hàng tới.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã địa chỉ.
  - `userId` (INT, FK -> `users.id`): Khách hàng sở hữu địa chỉ này.
  - `hotel_id` (INT, FK -> `hotels.id`): Khách sạn khách đang ở.
  - `room_number` (VARCHAR(20)): Số phòng (Ví dụ: `KA206`, `Villa 05`).
  - `guest_name` (VARCHAR(50)): Tên người nhận trong phòng.
  - `guest_phone` (VARCHAR(10)): Số điện thoại nhận hàng.
  - `note` (VARCHAR(255)): Ghi chú (Ví dụ: "Để trước cửa phòng", "Giao trước 23h").

### 5. Bảng `categories` (Danh mục hàng hóa)
- **Mục đích**: Phân loại sản phẩm (Đồ ăn vặt, Nước ngọt, Bia, Đồ dùng cá nhân,...).
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã danh mục.
  - `name` (VARCHAR(255)): Tên thể loại.
  - `description` (TEXT): Mô tả ngắn.
  - `image` (VARCHAR(255)): Icon danh mục hiển thị trên thanh cuộn ngang trang chủ app.

### 6. Bảng `products` (Kho hàng & Sản phẩm)
- **Mục đích**: Chứa toàn bộ mặt hàng được bày bán trên Midori Mart.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã sản phẩm.
  - `name` (VARCHAR(255)): Tên mặt hàng (Ví dụ: "Lay's Classic Potato Chips", "Bia Heineken").
  - `description` (TEXT): Mô tả chi tiết món hàng.
  - `price` (DECIMAL(10,2)): Đơn giá (VND).
  - `quantity` (INT): **Số lượng tồn kho thực tế**. (Trường quan trọng bị khóa `FOR UPDATE` khi đặt hàng).
  - `categoryId` (INT, FK -> `categories.id`): Thuộc danh mục nào.
  - `status` (TINYINT DEFAULT 1): 1 là đang mở bán, 0 là tạm ngừng kinh doanh.

### 7. Bảng `product_images` (Bộ sưu tập ảnh sản phẩm)
- **Mục đích**: Hỗ trợ 1 sản phẩm có nhiều ảnh góc chụp khác nhau để hiển thị ViewPager Image Slider.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã ảnh.
  - `product_id` (INT, FK -> `products.id` ON DELETE CASCADE): Thuộc sản phẩm nào.
  - `image_path` (VARCHAR(255)): Tên file ảnh lưu trên server.
  - `is_primary` (TINYINT DEFAULT 0): 1 là ảnh đại diện thu nhỏ (thumbnail).

### 8. Bảng `cart` (Giỏ hàng của khách)
- **Mục đích**: Lưu các món hàng khách đã chọn nhưng chưa bấm đặt hàng.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã dòng giỏ hàng.
  - `userId` (INT, FK -> `users.id`): Khách hàng sở hữu.
  - `productId` (INT, FK -> `products.id`): Món hàng đã chọn.
  - `quantity` (INT DEFAULT 1): Số lượng muốn mua.
  - **Khóa duy nhất (UNIQUE KEY)**: `unique_user_product(userId, productId)`: Đảm bảo 1 user không bị trùng 2 dòng cho cùng 1 sản phẩm, nếu bấm thêm lần 2 sẽ cộng dồn số lượng.

### 9. Bảng `orders` (Đơn đặt hàng)
- **Mục đích**: Lưu thông tin tổng quát của một đơn hàng.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã đơn hàng.
  - `userId` (INT, FK -> `users.id`): Khách hàng đặt mua.
  - `addressid` (INT, FK -> `address.id`): Thông tin khách sạn và số phòng nhận hàng.
  - `total` (DECIMAL(10,2)): Tổng số tiền thanh toán (Đã cộng phí ship 30.000đ).
  - `status` (VARCHAR(50)): Trạng thái thanh toán (`pending`: Chưa thanh toán COD; `paid`: Đã thanh toán qua ZaloPay/VISA).
  - `deliveryStatus` (VARCHAR(50)): Trạng thái vận chuyển:
    - `pending`: Đơn mới tạo.
    - `confirmed`: Đơn đã được xác nhận.
    - `preparing`: Nhân viên đang gom đồ vào giỏ.
    - `delivering`: Nhân viên đang di chuyển tới phòng khách.
    - `delivered_to_reception`: Đã gửi quầy lễ tân (theo yêu cầu).
    - `completed`: Khách đã nhận đồ thành công.
  - `staff_id` (INT, NULL, FK -> `users.id`): Nhân viên chịu trách nhiệm giao đơn này.

### 10. Bảng `orderdetails` (Chi tiết các món trong đơn hàng)
- **Mục đích**: Lưu vết lịch sử mua hàng (kể cả sau này giá gốc của sản phẩm có đổi thì hóa đơn cũ vẫn giữ nguyên giá lúc mua).
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã dòng chi tiết đơn.
  - `orderId` (INT, FK -> `orders.id` ON DELETE CASCADE): Thuộc đơn hàng nào.
  - `productId` (INT): Mã sản phẩm.
  - `productQuantity` (INT): Số lượng đã mua.
  - `price` (DECIMAL(10,2)): **Đơn giá tại thời điểm đặt hàng**.
  - `productName` (VARCHAR(255)): **Tên sản phẩm tại thời điểm đặt hàng**.

### 11. Bảng `reviews` (Đánh giá & Bình luận sản phẩm)
- **Mục đích**: Khách hàng đánh giá sao (1-5 sao) và để lại cảm nhận sau khi nhận đơn hàng thành công.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã đánh giá.
  - `userId` (INT, FK -> `users.id`): Người đánh giá.
  - `productId` (INT, FK -> `products.id`): Sản phẩm được đánh giá.
  - `orderId` (INT, FK -> `orders.id`): Đơn hàng đã mua (chỉ mua rồi mới được đánh giá).
  - `rating` (INT): Số sao (1 đến 5).
  - `comment` (TEXT): Nội dung bình luận.
  - `images` (TEXT): Danh sách ảnh chụp thực tế sản phẩm đính kèm (dạng chuỗi hoặc JSON).

### 12. Bảng `notifications` (Thông báo người dùng)
- **Mục đích**: Thông báo trạng thái đơn hàng (Ví dụ: "Order placed successfully 🛎️", "ZaloPay payment successful 💸").
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã thông báo.
  - `userId` (INT, FK -> `users.id`): Người nhận thông báo.
  - `title` (VARCHAR(255)): Tiêu đề ngắn có biểu tượng cảm xúc.
  - `message` (TEXT): Nội dung chi tiết thông báo.
  - `is_read` (TINYINT DEFAULT 0): 0 là chưa đọc, 1 là đã đọc.

### 13. Bảng `conversations` (Cuộc hội thoại Chat)
- **Mục đích**: Quản lý phiên trò chuyện giữa Khách hàng và Admin/Shop.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã cuộc hội thoại.
  - `user_id` (INT, FK -> `users.id`): Khách hàng.
  - `admin_id` (INT, FK -> `users.id`): Admin phụ trách.
  - `last_message` (TEXT): Nội dung tin nhắn cuối cùng để hiển thị ở màn hình danh sách chat của Admin.
  - `unread_count` (INT DEFAULT 0): Số tin nhắn Admin chưa xem.

### 14. Bảng `messages` (Chi tiết tin nhắn Chat)
- **Mục đích**: Lưu trữ từng tin nhắn trao đổi qua lại theo thời gian thực.
- **Cấu trúc**:
  - `id` (INT, PK, Auto Increment): Mã tin nhắn.
  - `conversation_id` (INT, FK -> `conversations.id` ON DELETE CASCADE): Thuộc hội thoại nào.
  - `sender_id` (INT, FK -> `users.id`): Người gửi tin (nếu sender_id == user_id là khách gửi; nếu sender_id == admin_id là admin gửi).
  - `message` (TEXT): Nội dung văn bản.
  - `image_url` (VARCHAR(255)): Link ảnh chụp gửi kèm trong khung chat (nếu có).
  - `is_read` (TINYINT DEFAULT 0): Đã xem hay chưa.

### 15. Bảng `categories_blog` & 16. Bảng `blogs` (Chuyên mục tin tức & Bài viết)
- **Mục đích**: Cung cấp cẩm nang du lịch, mẹo chọn món đêm khuya, thông tin ưu đãi khách sạn.
- **Cấu trúc**:
  - `categories_blog`: `id`, `name`, `description`.
  - `blogs`: `id`, `title`, `description`, `content` (LONGTEXT), `image`, `category_id` (FK -> `categories_blog.id`).
