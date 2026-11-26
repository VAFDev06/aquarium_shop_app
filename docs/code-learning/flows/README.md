# HỆ THỐNG GIẢNG DẠY LUỒNG THỰC THI SOURCE CODE (EXECUTION FLOWS)

---

Chào bạn, đây là bộ tài liệu **phân tích luồng thực thi (Execution Call Stack & Data Trace)** chi tiết nhất của dự án **Midori Mart**. 

Khác với các tài liệu tổng quan, các bài giảng trong thư mục này được viết theo phương pháp:
> **"Ngồi cạnh sinh viên — Đặt Breakpoint — Lần từng dòng code khi người dùng bấm nút — Theo dõi biến đổi dữ liệu từ Android qua Controller, Service, Repository, Database rồi quay lại UI"**.

---

## 1. Mục lục Danh sách các Luồng Thực thi Đã Biên soạn

| Tên bài giảng | Chức năng phân tích | Các tệp mã nguồn chính tham gia | Trạng thái |
|---|---|---|---|
| [**`01-login-execution.md`**](file:///d:/DACS%203/docs/code-learning/flows/01-login-execution.md) | **Đăng nhập & Quản lý phiên Token** | `LoginActivity.kt`, `RetrofitClient.kt`, `AuthController.java`, `AuthServiceImpl.java`, `UserRepositoryImpl.java`, `JwtUtils.java`, `TokenManager.kt` | **Đã hoàn thành 100%** |
| [**`02-product-list-execution.md`**](file:///d:/DACS%203/docs/code-learning/flows/02-product-list-execution.md) | **Tải Trang chủ, Danh mục & Chi tiết** | `HomeFragment.kt`, `HomeViewModel.kt`, `productController.java`, `ProductHomeServiceImpl.java`, `productDetailService.java`, `productRepositoryImpl.java` | **Đã hoàn thành 100%** |
| [**`03-product-crud-execution.md`**](file:///d:/DACS%203/docs/code-learning/flows/03-product-crud-execution.md) | **Quản trị Sản phẩm Admin (CRUD + Đa ảnh)** | `AdminProductManagementActivity.kt`, `AdminProductViewModel.kt`, `AdminProductController.java`, `product_images`, Soft vs Hard Delete | **Đã hoàn thành 100%** |
| [**`04-cart-execution.md`**](file:///d:/DACS%203/docs/code-learning/flows/04-cart-execution.md) | **Giỏ hàng: Thêm, Tăng/Giảm, Xóa & Tính tiền** | `ProductDetailFragment.kt`, `CartActivity.kt`, `CartAdapter.kt`, `CartController.java`, `CartRepositoryImpl.java` | **Đã hoàn thành 100%** |
| [**`05-checkout-order-execution.md`**](file:///d:/DACS%203/docs/code-learning/flows/05-checkout-order-execution.md) | **Đặt hàng COD & Khóa kho ACID `FOR UPDATE`** | `CheckoutActivity.kt`, `AddressSelectionActivity.kt`, `OrderController.java`, `OrderRepositoryImpl.java`, `notifications` | **Đã hoàn thành 100%** |
| [**`06-payment-execution.md`**](file:///d:/DACS%203/docs/code-learning/flows/06-payment-execution.md) | **Cổng thanh toán ZaloPay Sandbox & VISA** | `CheckoutActivity.kt` (`onResume`), `OrderController.java`, `HMACUtil.java`, `PaymentController.java`, ZaloPay API v2 | **Đã hoàn thành 100%** |
| [**`07-order-status-execution.md`**](file:///d:/DACS%203/docs/code-learning/flows/07-order-status-execution.md) | **Điều phối Đơn hàng Staff & Lịch sử Đơn** | `StaffDashboardActivity.kt`, `StaffOrderListActivity.kt`, `StaffController.java`, `OrderHistoryActivity.kt`, `OrderRepositoryImpl.java` | **Đã hoàn thành 100%** |
| [**`08-ai-chat-execution.md`**](file:///d:/DACS%203/docs/code-learning/flows/08-ai-chat-execution.md) | **Gemini 2.5 Flash RAG Chatbot & Camera Vision** | `AIChatFragment.kt`, `AIChatViewModel.kt`, `AIChatController.java`, `AIImageController.java`, `GeminiService.java` | **Đã hoàn thành 100%** |
| [**`09-other-features-execution.md`**](file:///d:/DACS%203/docs/code-learning/flows/09-other-features-execution.md) | **Chat Realtime STOMP & Đánh giá Review** | `chatFragment.kt`, `SocketManager.kt`, `chatController.java`, `WebSocketConfig.java`, `ReviewApiController.java` | **Đã hoàn thành 100%** |

---

## 2. Thứ tự học tập khuyến nghị

1. **Bắt đầu với `01-login-execution.md`**: Để hiểu toàn bộ quy trình từ lúc nhập Email/Password đến lúc có Token trong máy và mở đúng màn hình theo Role.
2. **Tiếp theo là `02-product-list-execution.md`**: Để hiểu cách Android gọi API GET, nạp LiveData và Adapter đổ lên RecyclerView.
3. **Nắm vững `03-product-crud-execution.md`**: Bài học kinh điển về lập trình CRUD đầy đủ 4 thao tác, xử lý upload đồng thời 4 ảnh chụp (`multipart/form-data`) và kỹ thuật Soft Delete chống lỗi khóa ngoại.
4. **Học chuỗi `04-cart-execution.md` -> `05-checkout-order-execution.md` -> `06-payment-execution.md`**: Đây là trái tim của đồ án — kiểm soát giao dịch ngân hàng, trừ tồn kho chống bán âm `SELECT ... FOR UPDATE` và cổng ZaloPay.
5. **Học `07-order-status-execution.md`**: Hiểu quy trình nhân viên phục vụ nhận đơn và cập nhật trạng thái đơn đến tay khách.
6. **Mở rộng với `08-ai-chat-execution.md` và `09-other-features-execution.md`**: Điểm cộng lớn trước hội đồng thi về công nghệ AI và WebSocket.
