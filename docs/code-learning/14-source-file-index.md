# 14 — DANH MỤC TẬP TIN MÃ NGUỒN ĐÃ KHẢO SÁT (SOURCE FILE INDEX)

---

> [!NOTE]
> Bảng danh mục thống kê toàn bộ các file mã nguồn cốt lõi trong dự án Midori Mart đã được đọc, đối chiếu và phân tích chi tiết.

---

## 1. Phân hệ Backend (`Backend_Midori`)

| Đường dẫn tệp tin | Gói (Package) | Tầng kiến trúc | Trách nhiệm & Chức năng chính | Trạng thái |
|---|---|---|---|---|
| `Bedacs3Application.java` | `com.example.BEDACS3` | Entrypoint | Điểm khởi đầu Spring Boot application, chứa hàm `main()` | Đã khảo sát |
| `Config/SecurityConfig.java` | `com.example.BEDACS3.security` | Security | Cấu hình lọc request, phân quyền Role, tắt CSRF, Stateless | Đã khảo sát |
| `Config/JwtAuthFilter.java` | `com.example.BEDACS3.security` | Security | Bộ lọc bắt Authorization Bearer token, gán SecurityContext | Đã khảo sát |
| `Config/JwtUtils.java` | `com.example.BEDACS3.security` | Security | Sinh và xác thực JWT token (15m access, 7d refresh) | Đã khảo sát |
| `Config/DatabaseDA.java` | `com.example.BEDACS3.Database` | Database | Quản lý kết nối JDBC nguyên bản `getConnection()` | Đã khảo sát |
| `Config/WebSocketConfig.java`| `com.example.BEDACS3.Config` | Realtime | Cấu hình STOMP endpoint `/ws-chat` và topic broker `/topic` | Đã khảo sát |
| `Config/PhotoConfig.java` | `com.example.BEDACS3.Config` | Static Web | Ánh xạ đường dẫn URL `/upload/**` vào thư mục đĩa `upload/` | Đã khảo sát |
| `Config/HMACUtil.java` | `com.example.BEDACS3.Config` | Security | Thuật toán băm HMAC-SHA256 phục vụ ký số đơn hàng ZaloPay | Đã khảo sát |
| `Config/ZaloPayConfig.java` | `com.example.BEDACS3.Config` | Payment | Lưu trữ AppID, Key1, Key2 của sandbox ZaloPay v2 | Đã khảo sát |
| `controller/AuthController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint đăng nhập, đăng ký và làm mới token ngầm | Đã khảo sát |
| `controller/UserController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint xem/sửa hồ sơ, đổi mật khẩu, quản lý địa chỉ phòng | Đã khảo sát |
| `controller/productController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint lấy danh sách hàng trang chủ, chi tiết sản phẩm | Đã khảo sát |
| `controller/ProductApiController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint thêm sản phẩm và upload tệp ảnh đại diện | Đã khảo sát |
| `controller/CartController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint thêm, sửa số lượng, xóa và lấy giỏ hàng | Đã khảo sát |
| `controller/OrderController.java`| `com.example.BEDACS3.controller` | Controller | Endpoint tạo đơn COD, tạo đơn ZaloPay và kiểm tra giao dịch | Đã khảo sát |
| `controller/PaymentController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint giả lập xác thực thanh toán qua thẻ quốc tế VISA | Đã khảo sát |
| `controller/ReviewApiController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint thêm đánh giá sản phẩm có kèm tệp ảnh | Đã khảo sát |
| `controller/NotificationController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint lấy danh sách chuông thông báo của khách | Đã khảo sát |
| `controller/BlogController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint đọc bài viết blog tin tức | Đã khảo sát |
| `controller/chatController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint lấy lịch sử chat, gửi tin và đẩy WebSocket tới Admin | Đã khảo sát |
| `controller/AIChatController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint gọi trợ lý AI tư vấn dựa trên hàng hóa trong kho | Đã khảo sát |
| `controller/AIImageController.java` | `com.example.BEDACS3.controller` | Controller | Endpoint nhận diện sản phẩm trong ảnh chụp bằng Gemini Vision | Đã khảo sát |
| `controller/StaffController.java`| `com.example.BEDACS3.controller` | Controller | Endpoint dashboard staff, nhận đơn (claim) và đổi trạng thái | Đã khảo sát |
| `controller/AdminHotelController.java` | `com.example.BEDACS3.controller` | Controller | Quản lý khách sạn đối tác, phân công nhân viên giao đơn | Đã khảo sát |
| `controller/AdminStaffController.java` | `com.example.BEDACS3.controller` | Controller | Quản lý tài khoản nhân viên (CRUD) | Đã khảo sát |
| `controller/AdminStatisticsController.java` | `com.example.BEDACS3.controller` | Controller | Thống kê doanh thu đa chiều (giờ, ngày, tuần, tháng, top 10) | Đã khảo sát |
| `controller/AdminProductController.java` | `com.example.BEDACS3.controller` | Controller | Quản trị hàng hóa, số lượng tồn kho, đa ảnh chụp | Đã khảo sát |
| `controller/AdminCategoryController.java`| `com.example.BEDACS3.controller` | Controller | Quản trị danh mục hàng hóa | Đã khảo sát |
| `controller/AdminBlogController.java` | `com.example.BEDACS3.controller` | Controller | Soạn bài viết blog và upload ảnh đại diện | Đã khảo sát |
| `controller/AdminChatController.java` | `com.example.BEDACS3.controller` | Controller | Quản trị danh sách hội thoại, gửi tin trả lời khách hàng | Đã khảo sát |
| `Service/impl/AuthServiceImpl.java` | `com.example.BEDACS3.Service.impl` | Service | Nghiệp vụ BCrypt matches, nạp quyền, sinh token | Đã khảo sát |
| `Service/GeminiService.java` | `com.example.BEDACS3.Service` | Service | Tích hợp Google Gemini 2.5 Flash RAG Chatbot & Vision | Đã khảo sát |
| `Repository/impl/OrderRepositoryImpl.java` | `com.example.BEDACS3.Repository.impl` | Repository | Quản lý Transaction ACID, khóa bi quan `FOR UPDATE` | Đã khảo sát |
| `Repository/impl/AdminStatisticsRepositoryImpl.java`| `com.example.BEDACS3.Repository.impl` | Repository | Hơn 500 dòng SQL phân tích số liệu kinh doanh | Đã khảo sát |
| `Repository/impl/UserRepositoryImpl.java` | `com.example.BEDACS3.Repository.impl` | Repository | Thao tác tài khoản người dùng, đếm số đơn theo trạng thái | Đã khảo sát |
| `Repository/impl/productRepositoryImpl.java` | `com.example.BEDACS3.Repository.impl` | Repository | Truy vấn danh sách hàng, chi tiết, tìm kiếm và cập nhật kho | Đã khảo sát |
| `midorimart.sql` | Root Backend | Database Schema | Script khởi tạo 16 bảng CSDL và nạp dữ liệu mẫu ban đầu | Đã khảo sát |

---

## 2. Phân hệ Android Client (`Midori`)

| Đường dẫn tệp tin | Tầng kiến trúc | Trách nhiệm & Chức năng chính | Trạng thái |
|---|---|---|---|
| `App.kt` | Application | Kế thừa Android Application, khởi tạo đa ngôn ngữ LocaleHelper | Đã khảo sát |
| `Token/TokenManager.kt` | Storage Utility | Quản lý SharedPreferences lưu cặp Token, Role, Ngôn ngữ | Đã khảo sát |
| `network/RetrofitClient.kt` | Network Core | Khởi tạo Retrofit, tự động đính kèm Token và Silent Refresh ngầm | Đã khảo sát |
| `network/SocketManager.kt` | Realtime Network | Quản lý kết nối STOMP WebSocket qua RxJava2 và tự kết nối lại | Đã khảo sát |
| `api/ApiService.kt` | Network Interface | Khai báo toàn bộ hơn 60 API endpoints bằng Coroutine `suspend fun` | Đã khảo sát |
| `util/UiState.kt` | Architecture Model | Sealed class quản lý 4 trạng thái màn hình (Idle, Loading, Success, Error)| Đã khảo sát |
| `util/LocaleHelper.kt` | Localization | Can thiệp Context chuyển đổi ngôn ngữ Anh - Việt lập tức | Đã khảo sát |
| `ui/auth/SplashActivity.kt` | UI / Navigation | Màn hình chờ, kiểm tra token và điều hướng tự động theo 3 Role | Đã khảo sát |
| `ui/auth/LoginActivity.kt` | UI Auth | Màn hình đăng nhập tài khoản | Đã khảo sát |
| `ui/auth/RegisterActivity.kt` | UI Auth | Màn hình đăng ký khách hàng mới (mặc định roleid = 3) | Đã khảo sát |
| `ui/home/HomeActivity.kt` | UI Container | Chứa NafisBottomNavigation và điều hướng 4 Fragment chính | Đã khảo sát |
| `ui/home/HomeFragment.kt` & `HomeViewModel.kt` | UI / ViewModel | Hiển thị danh mục, banner Lottie, danh sách sản phẩm | Đã khảo sát |
| `ui/home/ProductDetailFragment.kt` & ViewModel | UI / ViewModel | Chi tiết món hàng, ViewPager2 trượt ảnh, chọn số lượng mua | Đã khảo sát |
| `ui/home/SearchFragment.kt` | UI Search | Tìm kiếm sản phẩm theo từ khóa và danh mục | Đã khảo sát |
| `ui/cart/CartActivity.kt` | UI Cart | Xem giỏ hàng, tăng giảm số lượng, chọn món đi thanh toán | Đã khảo sát |
| `ui/checkout/CheckoutActivity.kt` | UI Checkout | Chọn phòng khách sạn, thanh toán COD / ZaloPay / VISA | Đã khảo sát |
| `ui/checkout/AddressSelectionActivity.kt` | UI Checkout | Danh sách phòng đã lưu và chọn nhanh | Đã khảo sát |
| `ui/checkout/AddEditAddressActivity.kt` | UI Checkout | Thêm/sửa thông tin phòng và khách sạn lưu trú | Đã khảo sát |
| `ui/Order/OrderHistoryActivity.kt` | UI Order | Quản lý lịch sử đơn hàng qua 3 tab trạng thái | Đã khảo sát |
| `ui/Order/OrderDetailActivity.kt` | UI Order | Xem chi tiết từng món đồ, số phòng, nhân viên phụ trách | Đã khảo sát |
| `ui/chat/chatFragment.kt` & `ChatViewModel.kt` | UI Realtime Chat | Khung chat trực tiếp với nhân viên qua WebSocket STOMP | Đã khảo sát |
| `ui/chat/AIChatFragment.kt` & `AIChatViewModel.kt`| UI AI Assistant | BottomSheet trợ lý AI Gemini 2.5 Flash & Camera Scanner | Đã khảo sát |
| `ui/profile/ProfileFragment.kt` | UI Profile | Xem thông tin cá nhân, số lượng đơn hàng, đổi ngôn ngữ | Đã khảo sát |
| `ui/profile/EditProfileActivity.kt` | UI Profile | Đổi tên, số điện thoại và upload avatar | Đã khảo sát |
| `ui/profile/ChangePasswordActivity.kt` | UI Profile | Đổi mật khẩu tài khoản | Đã khảo sát |
| `ui/notification/NotificationFragment.kt` | UI Notification | Danh sách chuông thông báo biến động đơn hàng | Đã khảo sát |
| `ui/blog/BlogFragment.kt` & Detail | UI Blog | Đọc tin tức và cẩm nang siêu thị | Đã khảo sát |
| `ui/staff/StaffDashboardActivity.kt` & ViewModel | UI Staff | Bảng điều khiển công việc ca trực của nhân viên | Đã khảo sát |
| `ui/staff/StaffOrderListActivity.kt` | UI Staff | Danh sách đơn hàng cần nhận ("claim") và đi giao | Đã khảo sát |
| `ui/staff/StaffOrderDetailActivity.kt` | UI Staff | Chi tiết đơn giao: số phòng khách sạn, nút đổi trạng thái | Đã khảo sát |
| `ui/admin/AdminDashboardActivity.kt` & ViewModel | UI Admin | Bảng điều khiển quản trị tổng quan của Admin | Đã khảo sát |
| `ui/admin/AdminStatisticsActivity.kt` & ViewModel| UI Admin | Xem biểu đồ doanh thu theo giờ, ngày, tháng, top bán chạy | Đã khảo sát |
| `ui/admin/AdminHotelManagementActivity.kt` | UI Admin | Quản lý danh sách khách sạn & resort đối tác | Đã khảo sát |
| `ui/admin/AdminStaffManagementActivity.kt` | UI Admin | Quản lý tài khoản nhân viên phục vụ | Đã khảo sát |
| `ui/admin/AdminUserManagementActivity.kt` | UI Admin | Quản lý và khóa/mở tài khoản khách hàng | Đã khảo sát |
| `ui/admin/AdminProductManagementActivity.kt` | UI Admin | Quản lý kho hàng, giá bán, upload nhiều ảnh sản phẩm | Đã khảo sát |
| `ui/admin/AdminCategoryManagementActivity.kt` | UI Admin | Quản lý thể loại hàng hóa | Đã khảo sát |
| `ui/admin/AdminBlogManagementActivity.kt` | UI Admin | Soạn thảo và đăng bài viết blog | Đã khảo sát |
| `ui/admin/AdminConversationListActivity.kt` | UI Admin | Quản lý các hộp thư hội thoại của khách | Đã khảo sát |
| `ui/admin/AdminChatActivity.kt` | UI Admin | Chat hỗ trợ khách hàng theo thời gian thực | Đã khảo sát |
| `res/navigation/nav_thuysinh.xml` | Navigation Graph | Đồ thị điều hướng phân hệ Khách hàng Jetpack Navigation | Đã khảo sát |
