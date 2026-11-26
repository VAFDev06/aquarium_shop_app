# 05 — TÀI LIỆU TOÀN BỘ RESTFUL API ENDPOINTS (API REFERENCE)

---

> [!NOTE]
> Mọi Endpoint được đối chiếu trực tiếp từ các file `@RestController` trong `Backend_Midori/src/main/java/com/example/BEMidori/controller/` và Interface Retrofit `ApiService.kt` trong Android.
> - **Base URL Android Emulator**: `http://10.0.2.2:8081` (hoặc `http://localhost:8081` khi test bằng Postman).
> - **Quy ước Header xác thực**: Các API có yêu cầu `[Auth]` bắt buộc phải có Header:
>   `Authorization: Bearer <Access-Token>`

---

## 1. Nhóm API Xác thực & Người dùng (Authentication & User)

| HTTP | Đường dẫn (Path) | Quyền | Controller xử lý | Request Body / Param | Response trả về | Mục đích nghiệp vụ |
|---|---|---|---|---|---|---|
| `POST` | `/api/auth/login` | Public | `AuthController` | JSON `LoginRequest` (email, password) | `AuthResponse` (user, accessToken, refreshToken, role) | Đăng nhập tài khoản |
| `POST` | `/api/auth/register` | Public | `AuthController` | JSON `RegisterRequest` (name, email, password, numberPhone) | `AuthResponse` | Đăng ký tài khoản khách hàng mới |
| `POST` | `/api/auth/refresh` | Public | `AuthController` | JSON `RefreshTokenRequest` (refreshToken) | `AuthResponse` (cấp accessToken mới) | Làm mới Access Token ngầm khi bị hết hạn |
| `GET` | `/api/user/profile` | `[Auth]` | `UserController` | Không (Lấy email từ Token) | `UserProfileDTO` + số đơn hàng theo trạng thái | Lấy thông tin tài khoản hiển thị lên Profile |
| `PUT` | `/api/user/update-profile` | `[Auth]` | `UserController` | Multipart: `name`, `phone`, `file` (ảnh đại diện) | `AuthResponse` | Cập nhật tên, SĐT và ảnh đại diện |
| `PUT` | `/api/user/change-password` | `[Auth]` | `UserController` | JSON: `oldPassword`, `newPassword` | Text thông báo | Đổi mật khẩu tài khoản |
| `GET` | `/api/user/address/my-addresses` | `[Auth]` | `UserController` | Không | `List<AddressDTO>` | Lấy danh sách phòng/khách sạn đã lưu |
| `GET` | `/api/user/address/hotels` | `[Auth]` | `UserController` | Không | `List<HotelDTO>` | Lấy danh sách khách sạn đối tác để chọn |
| `POST` | `/api/user/address/add` | `[Auth]` | `UserController` | JSON `AddressRequest` (hotel_id, room_number, guest_name, guest_phone, note) | Text thông báo | Thêm thông tin phòng khách sạn mới |
| `PUT` | `/api/user/address/update` | `[Auth]` | `UserController` | JSON `AddressRequest` (id, hotel_id, room_number,...) | Text thông báo | Cập nhật thông tin phòng |
| `DELETE` | `/api/user/address/delete/{id}` | `[Auth]` | `UserController` | Path `id` | Text thông báo | Xóa địa chỉ phòng |

---

## 2. Nhóm API Sản phẩm & Trang chủ (Products & Catalog)

| HTTP | Đường dẫn (Path) | Quyền | Controller xử lý | Request Body / Param | Response trả về | Mục đích nghiệp vụ |
|---|---|---|---|---|---|---|
| `GET` | `/api/home/products` | `[Auth]` | `productController` | Không | `List<ProductHomeDTO>` | Lấy danh mục và danh sách sản phẩm còn bán |
| `GET` | `/api/home/products/{id}` | `[Auth]` | `productController` | Path `id` (mã sản phẩm) | `productDetailDTO` (thông tin + list ảnh) | Xem trang chi tiết sản phẩm |
| `GET` | `/api/home/products/{id}/reviews` | `[Auth]` | `productController` | Path `id` | `List<ReviewDTO>` | Xem toàn bộ đánh giá của sản phẩm |
| `GET` | `/api/blogs` | `[Auth]` | `BlogController` | Không | `List<BlogDTO>` | Lấy danh sách bài viết blog giới thiệu |

---

## 3. Nhóm API Giỏ hàng (Cart)

| HTTP | Đường dẫn (Path) | Quyền | Controller xử lý | Request Body / Param | Response trả về | Mục đích nghiệp vụ |
|---|---|---|---|---|---|---|
| `POST` | `/api/cart/add` | `[Auth]` | `CartController` | Query: `productId`, `quantity` | Text thông báo | Thêm món hàng vào giỏ (hoặc cộng dồn) |
| `GET` | `/api/cart/my-cart` | `[Auth]` | `CartController` | Không | `List<CartItemDTO>` | Xem danh sách các món đồ trong giỏ hàng |
| `PUT` | `/api/cart/update` | `[Auth]` | `CartController` | Query: `cartId`, `quantity` | Text thông báo | Tăng/giảm số lượng món đồ trong giỏ |
| `DELETE` | `/api/cart/remove/{cartId}`| `[Auth]` | `CartController` | Path `cartId` | Text thông báo | Xóa hẳn một món đồ khỏi giỏ |

---

## 4. Nhóm API Đặt hàng & Cổng thanh toán (Orders & Payments)

| HTTP | Đường dẫn (Path) | Quyền | Controller xử lý | Request Body / Param | Response trả về | Mục đích nghiệp vụ |
|---|---|---|---|---|---|---|
| `GET` | `/api/order/my-orders` | `[Auth]` | `OrderController` | Query `status` (0: Chờ duyệt, 1: Đang giao, 2: Xong) | `List<OrderDTO>` | Xem lịch sử đơn hàng theo từng Tab |
| `GET` | `/api/order/order-items` | `[Auth]` | `OrderController` | Query `orderId` | `List<OrderItemDTO>` (kèm cờ `reviewed`) | Xem các món trong đơn và kiểm tra đã đánh giá chưa |
| `POST` | `/api/order/create` | `[Auth]` | `OrderController` | JSON `OrderRequest` (addressId, totalAmount, paymentMethod, items) | Text thông báo | Tạo đơn hàng (dành cho COD và sau khi VISA duyệt) |
| `POST` | `/api/order/create-zalopay` | `[Auth]` | `OrderController` | JSON `OrderRequest` | JSON ZaloPay (`order_url`, `app_trans_id`) | Tạo link thanh toán cổng ZaloPay Sandbox v2 |
| `POST` | `/api/order/check-zalopay` | `[Auth]` | `OrderController` | Query `app_trans_id`, Body `OrderRequest` | Text thông báo | Kiểm tra giao dịch ZaloPay và lưu đơn hàng vào DB |
| `POST` | `/api/payment/visa` | `[Auth]` | `PaymentController` | JSON: `amount`, `currency` | JSON: `success`, `transactionId` | Giả lập cổng thanh toán thẻ quốc tế VISA |

---

## 5. Nhóm API Trợ lý Thông minh AI (Google Gemini 2.5 Flash)

| HTTP | Đường dẫn (Path) | Quyền | Controller xử lý | Request Body / Param | Response trả về | Mục đích nghiệp vụ |
|---|---|---|---|---|---|---|
| `POST` | `/api/ai-chat/ask` | `[Auth]` | `AIChatController` | JSON `AIChatRequest` (message, language) | JSON `AIChatResponse` (reply) | Chatbot tư vấn RAG dựa trên hàng thực tế trong kho |
| `POST` | `/api/ai/recognize-image` | `[Auth]` | `AIImageController` | Multipart: `image` (file ảnh chụp camera) | `ImageRecognitionResponse` (list products tìm thấy) | Nhận diện sản phẩm trong ảnh bằng Gemini Vision |

---

## 6. Nhóm API Tương tác: Đánh giá, Thông báo, Chat Realtime

| HTTP | Đường dẫn (Path) | Quyền | Controller xử lý | Request Body / Param | Response trả về | Mục đích nghiệp vụ |
|---|---|---|---|---|---|---|
| `GET` | `/api/notifications/my-notifications` | `[Auth]` | `NotificationController`| Không | `List<NotificationDTO>` | Lấy danh sách chuông thông báo đơn hàng |
| `POST` | `/api/reviews/add` | `[Auth]` | `ReviewApiController` | Multipart: `productId`, `orderId`, `rating`, `comment`, `images` | Text thông báo | Gửi đánh giá sao kèm ảnh chụp sau khi nhận hàng |
| `GET` | `/api/chat/admin` | `[Auth]` | `chatController` | Không | JSON: `adminId`, `name` | Lấy mã Admin trực máy để mở khung chat |
| `GET` | `/api/chat/history` | `[Auth]` | `chatController` | Query: `adminId` | `List<ChatDTO>` | Tải toàn bộ tin nhắn cũ giữa khách và Admin |
| `POST` | `/api/chat/send` | `[Auth]` | `chatController` | JSON: `adminId`, `message`, `imageUrl` | `ChatDTO` (gửi xong bắn tiếp WebSocket) | Gửi tin nhắn văn bản / hình ảnh tới Admin |
| `GET` | `/api/chat/unread-count` | `[Auth]` | `chatController` | Không | `int` (số tin chưa đọc) | Hiển thị chấm đỏ thông báo tin nhắn mới |
| `PUT` | `/api/chat/mark-read` | `[Auth]` | `chatController` | Query: `adminId` | Text thông báo | Đánh dấu khách đã đọc hết tin |
| `POST` | `/api/chat/upload-image` | `[Auth]` | `chatController` | Multipart: `image` | `BaseResponse` chứa link ảnh | Tải ảnh chụp lên để gửi kèm trong tin nhắn |

---

## 7. Nhóm API Điều phối Nhân viên (Staff Delivery)

| HTTP | Đường dẫn (Path) | Quyền | Controller xử lý | Request Body / Param | Response trả về | Mục đích nghiệp vụ |
|---|---|---|---|---|---|---|
| `GET` | `/api/staff/dashboard/metrics` | `[Staff/Admin]` | `StaffController` | Không | JSON 4 chỉ số (new, preparing, delivering, completed) | Đổ số liệu thống kê lên Dashboard của Staff |
| `GET` | `/api/staff/orders/my-orders` | `[Staff/Admin]` | `StaffController` | Không | `List<OrderDTO>` | Xem danh sách đơn do chính mình nhận đi giao |
| `GET` | `/api/staff/orders` | `[Staff/Admin]` | `StaffController` | Query `status` (mặc định "confirmed") | `List<OrderDTO>` | Xem các đơn đang chờ nhân viên tới nhận |
| `POST` | `/api/staff/orders/{id}/claim` | `[Staff/Admin]` | `StaffController` | Path `id` (mã đơn hàng) | Text thông báo | Nhân viên bấm nhận giao đơn này (`staff_id = me`) |
| `PUT` | `/api/staff/orders/{id}/status` | `[Staff/Admin]` | `StaffController` | Path `id`, Body JSON: `status` | Text thông báo | Chuyển trạng thái (`preparing` -> `delivering` -> `completed`)|
| `GET` | `/api/staff/orders/{id}` | `[Staff/Admin]` | `StaffController` | Path `id` | `OrderDTO` chi tiết | Xem số phòng khách sạn và món đồ cần mang đi |

---

## 8. Nhóm API Quản trị Quản lý (Admin Management)

| HTTP | Đường dẫn (Path) | Quyền | Controller xử lý | Mục đích nghiệp vụ |
|---|---|---|---|---|
| `GET` | `/api/admin/hotels/overview` | `[Admin]` | `AdminHotelController` | Tổng quan: Doanh thu, tổng đơn, số khách sạn, số nhân viên |
| `GET` | `/api/admin/statistics/overview` | `[Admin]` | `AdminStatisticsController` | Thống kê doanh thu theo khoảng thời gian tùy chọn |
| `GET` | `/api/admin/statistics/revenue/hourly` | `[Admin]` | `AdminStatisticsController` | Biểu đồ doanh thu theo 24 giờ trong ngày |
| `GET` | `/api/admin/statistics/revenue/daily` | `[Admin]` | `AdminStatisticsController` | Doanh thu theo từng ngày trong tuần / tháng |
| `GET` | `/api/admin/statistics/revenue/weekly` | `[Admin]` | `AdminStatisticsController` | Doanh thu theo tuần gần nhất |
| `GET` | `/api/admin/statistics/revenue/monthly` | `[Admin]` | `AdminStatisticsController` | Doanh thu theo 12 tháng trong năm |
| `GET` | `/api/admin/statistics/revenue/yearly` | `[Admin]` | `AdminStatisticsController` | Doanh thu qua các năm |
| `GET` | `/api/admin/statistics/top-products` | `[Admin]` | `AdminStatisticsController` | Top 10 sản phẩm bán chạy nhất kèm số lượng và doanh thu |
| `GET` | `/api/admin/statistics/hotels` | `[Admin]` | `AdminStatisticsController` | Phân bổ đơn hàng và doanh thu theo từng khách sạn đối tác |
| `GET` | `/api/admin/statistics/orders` | `[Admin]` | `AdminStatisticsController` | Cơ cấu phân bổ trạng thái đơn hàng (đã xong, đang giao, đã hủy) |
| `GET / POST / PUT / DELETE` | `/api/admin/hotels/**` | `[Admin]` | `AdminHotelController` | Quản trị Khách sạn đối tác (CRUD) & Phân công nhân viên |
| `GET / POST / PUT / DELETE` | `/api/admin/staff/**` | `[Admin]` | `AdminStaffController` | Quản trị tài khoản Nhân viên (CRUD) |
| `GET / PUT / DELETE` | `/api/admin/users/**` | `[Admin]` | `AdminUserController` | Quản trị Khách hàng: Khóa tài khoản, xem lịch sử |
| `GET / POST / PUT / DELETE` | `/api/admin/blogs/**` | `[Admin]` | `AdminBlogController` | Quản trị bài viết Blog, upload ảnh bài viết |
| `GET / POST / PUT / DELETE` | `/api/admin/products/**` | `[Admin/Staff]`| `AdminProductController` | Quản trị sản phẩm, cập nhật tồn kho, upload nhiều ảnh |
| `GET / POST / PUT / DELETE` | `/api/admin/categories/**`| `[Admin]` | `AdminCategoryController` | Quản trị thể loại sản phẩm |
| `GET / POST / PUT` | `/api/admin/chat/**` | `[Public/Admin]`| `AdminChatController` | Quản trị hộp thư hỗ trợ khách hàng, trả lời tin nhắn |
