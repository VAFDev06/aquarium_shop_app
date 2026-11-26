# 01 — CẤU TRÚC THƯ MỤC VÀ VAI TRÒ CÁC TẬP TIN DỰ ÁN

---

## 1. Cây thư mục tổng quát (Project Root)

Dự án gồm 2 module độc lập lớn nằm trong cùng một repository:

```text
d:\DACS 3\
├── Backend_Midori/          # Module Server Spring Boot (Java 17, Maven)
├── Midori/                  # Module Mobile Client Android (Kotlin, Gradle)
├── docs/                   # Tài liệu hướng dẫn & giải mã source code (Được tạo cho sinh viên)
│   └── code-learning/
└── .git/                   # Thư mục quản lý phiên bản Git
```

---

## 2. Chi tiết Module Backend (`Backend_Midori`)

Module Backend được cấu trúc theo chuẩn Maven Spring Boot, áp dụng phân tầng Layered Architecture (Controller → Service → Repository → DatabaseDA):

```text
Backend_Midori/
├── pom.xml                               # File khai báo thư viện Maven & build configuration
├── midorimart.sql                        # Script dump CSDL MySQL hoàn chỉnh (schema + seed data)
├── upload/                               # Thư mục vật lý lưu trữ ảnh upload (sản phẩm, blog, chat, avatar)
├── src/
│   ├── main/
│   │   ├── resources/
│   │   │   ├── application.properties    # Cấu hình cổng server (8081), giới hạn upload file (10MB/50MB)
│   │   │   └── db_migration.sql          # Script di chuyển CSDL: thêm bảng hotels, cột hotel_id, staff_id
│   │   └── java/com/example/BEMidori/
│   │       ├── Bedacs3Application.java   # Lớp Main chứa hàm main() khởi động Spring Boot
│   │       ├── Config/                   # Cấu hình hệ thống & tiện ích tích hợp
│   │       │   ├── HMACUtil.java         # Mã hóa dữ liệu chuẩn HMAC-SHA256 (dùng cho ZaloPay MAC)
│   │       │   ├── PhotoConfig.java      # Cấu hình Spring MVC mở đường dẫn phục vụ ảnh tĩnh (/upload/**)
│   │       │   ├── WebSocketConfig.java  # Cấu hình Endpoint WebSocket (/ws-chat) & Message Broker (/topic)
│   │       │   └── ZaloPayConfig.java    # Thông số cấu hình sandbox ZaloPay (AppID, Key1, Key2, CreateUrl)
│   │       ├── Database/
│   │       │   └── DatabaseDA.java       # Quản lý kết nối JDBC nguyên bản (URL: jdbc:mysql://localhost:3306/midorimart)
│   │       ├── security/                 # Phân hệ bảo mật Spring Security & JWT
│   │       │   ├── SecurityConfig.java   # Khai báo SecurityFilterChain, phân quyền URL theo Role, tắt CSRF
│   │       │   ├── JwtAuthFilter.java    # Bộ lọc OncePerRequestFilter bắt Header Authorization Bearer
│   │       │   └── JwtUtils.java         # Sinh & xác thực Token JWT (Access 15 phút, Refresh 7 ngày)
│   │       ├── controller/               # Tầng tiếp nhận HTTP Request & trả về JSON (22 Controllers)
│   │       │   ├── AuthController.java             # /api/auth: Login, Register, Refresh Token
│   │       │   ├── UserController.java             # /api/user: Xem hồ sơ, sửa avatar, đổi mật khẩu, địa chỉ nhận hàng
│   │       │   ├── productController.java          # /api/home: Lấy danh sách sản phẩm trang chủ, chi tiết sản phẩm
│   │       │   ├── ProductApiController.java       # /api/products: Upload sản phẩm kèm đa ảnh
│   │       │   ├── CartController.java             # /api/cart: Thêm, sửa, xóa, lấy giỏ hàng của user
│   │       │   ├── OrderController.java            # /api/order: Đặt hàng COD, tạo đơn ZaloPay, kiểm tra giao dịch ZaloPay
│   │       │   ├── PaymentController.java          # /api/payment/visa: Cổng thanh toán giả lập thẻ tín dụng VISA
│   │       │   ├── ReviewApiController.java        # /api/reviews: Viết đánh giá sản phẩm có kèm ảnh chụp
│   │       │   ├── NotificationController.java     # /api/notifications: Lấy danh sách thông báo của user
│   │       │   ├── BlogController.java             # /api/blogs: Lấy danh sách tin tức & mẹo vặt cho khách hàng
│   │       │   ├── chatController.java             # /api/chat: Lấy admin mặc định, lịch sử tin nhắn, upload ảnh chat
│   │       │   ├── AIChatController.java           # /api/ai-chat/ask: Chatbot Gemini tư vấn dựa trên hàng trong kho
│   │       │   ├── AIImageController.java          # /api/ai/recognize-image: Nhận diện sản phẩm bằng Gemini Multimodal Vision
│   │       │   ├── StaffController.java            # /api/staff: Thống kê dashboard staff, nhận đơn (claim), đổi trạng thái giao
│   │       │   ├── AdminDashboardController.java   # (Xem chi tiết tổng quan admin trong AdminHotelController)
│   │       │   ├── AdminStatisticsController.java  # /api/admin/statistics: Thống kê doanh thu theo giờ, ngày, tuần, tháng, top bán chạy
│   │       │   ├── AdminHotelController.java       # /api/admin/hotels: CRUD khách sạn đối tác, phân bổ nhân viên cho đơn
│   │       │   ├── AdminStaffController.java       # /api/admin/staff: CRUD tài khoản nhân viên
│   │       │   ├── AdminUserController.java        # /api/admin/users: Khóa/mở tài khoản, phân quyền người dùng
│   │       │   ├── AdminProductController.java     # /api/admin/products: CRUD sản phẩm, danh mục, tải ảnh lên server
│   │       │   ├── AdminCategoryController.java    # /api/admin/categories: CRUD thể loại hàng hóa
│   │       │   ├── AdminBlogController.java        # /api/admin/blogs: CRUD bài viết giới thiệu & tin tức
│   │       │   └── AdminChatController.java        # /api/admin/chat: Quản lý các cuộc hội thoại khách hàng, gửi tin trả lời
│   │       ├── Service/                  # Tầng xử lý nghiệp vụ trung gian (Business Logic Layer)
│   │       │   ├── AuthService.java & AuthServiceImpl.java               # Xử lý logic đăng nhập, băm BCrypt, sinh JWT
│   │       │   ├── UserDetailsService.java                               # Nạp quyền và tài khoản cho Spring Security
│   │       │   ├── ProductHomeService.java & productHomeSeviceImpl.java  # Lấy danh sách sản phẩm trang chủ
│   │       │   ├── productDetailService.java & productDetailSeviceImpl.java # Lấy chi tiết sản phẩm & ảnh liên quan
│   │       │   ├── reviewService.java & reviewServiceImpl.java           # Đánh giá & tính trung bình sao
│   │       │   ├── BlogService.java & BlogServiceImpl.java               # Đọc bài viết blog
│   │       │   ├── ChatService.java & ChatServiceImpl.java               # Lưu trữ và lấy tin nhắn chat
│   │       │   ├── AdminStatisticsService.java & AdminStatisticsServiceImpl.java # Tính toán số liệu doanh thu
│   │       │   ├── GeminiService.java                                    # Tích hợp Google Gemini 2.5 Flash (RAG & Vision)
│   │       │   └── model/                                                # Các DTO / Request / Response Models trao đổi
│   │       │       ├── auth/             # LoginRequest, RegisterRequest, AuthResponse, UserDTO, RefreshTokenRequest
│   │       │       ├── products/         # ProductHomeDTO, productDetailDTO, ReviewDTO
│   │       │       ├── cart/             # CartItemRequest, CartItemDTO
│   │       │       ├── order/            # OrderDTO, OrderItemDTO, OrderRequest
│   │       │       ├── chat/             # ChatDTO, ConversationDTO
│   │       │       ├── address/          # AddressRequest, HotelDTO
│   │       │       ├── blog/             # BlogDTO
│   │       │       └── notification/     # NotificationDTO
│   │       └── Repository/               # Tầng truy cập CSDL bằng JDBC nguyên bản
│   │           ├── entity/               # Ánh xạ cấu trúc bảng (AddressEntity, ProductEntity, OrderEntity,...)
│   │           ├── impl/                 # Các lớp thực thi câu lệnh SQL PreparedStatement thực tế (15 file impl)
│   │           └── *.java (Interfaces)   # Khai báo các phương thức nghiệp vụ CSDL
```

---

## 3. Chi tiết Module Android Client (`Midori`)

Module Android được tổ chức theo chuẩn Google Android Jetpack, sử dụng kiến trúc MVVM:

```text
Midori/
├── app/
│   ├── build.gradle                      # Cấu hình SDK (min 28, target 34, compile 36), dependencies, ViewBinding
│   ├── src/main/
│   │   ├── AndroidManifest.xml           # Khai báo quyền (INTERNET, CAMERA), Application class, các Activity
│   │   ├── res/
│   │   │   ├── layout/                   # Các file XML định nghĩa giao diện (Activity, Fragment, Item Adapter)
│   │   │   ├── navigation/
│   │   │   │   └── nav_thuysinh.xml      # Jetpack Navigation Graph cho toàn bộ luồng khách hàng
│   │   │   ├── values/                   # colors.xml, strings.xml (hỗ trợ đa ngôn ngữ Anh-Việt), styles.xml
│   │   │   └── drawable/                 # Icon, hình ảnh vector, background bo góc
│   │   └── java/com/example/dacs3/
│   │       ├── App.kt                    # Lớp Application kế thừa Android Application, khởi tạo đa ngôn ngữ
│   │       ├── MainActivity.kt           # Activity rỗng phụ trợ
│   │       ├── Token/
│   │       │   └── TokenManager.kt       # Quản lý SharedPreferences lưu AccessToken, RefreshToken, Role, Language
│   │       ├── network/
│   │       │   ├── RetrofitClient.kt     # Khởi tạo Retrofit, đính kèm Token Interceptor, Silent Refresh Token ngầm
│   │       │   └── SocketManager.kt      # Quản lý kết nối STOMP WebSocket với Spring Boot qua RxJava2
│   │       ├── api/
│   │       │   └── ApiService.kt         # Interface Retrofit chứa toàn bộ 60+ API endpoints của hệ thống
│   │       ├── util/
│   │       │   ├── UiState.kt            # Sealed class quản lý trạng thái màn hình: Idle, Loading, Success, Error
│   │       │   └── LocaleHelper.kt       # Tiện ích chuyển đổi ngôn ngữ ứng dụng tức thời (vi / en)
│   │       ├── model/                    # Các Data Class (DTO) hứng dữ liệu JSON trả về từ Backend
│   │       │   ├── AuthModels.kt         # LoginRequest, RegisterRequest, AuthResponse
│   │       │   ├── ProductHomeDTO.kt     # Sản phẩm trang chủ, danh mục
│   │       │   ├── productDetailDTO.kt   # Chi tiết sản phẩm, danh sách ảnh
│   │       │   ├── CartItemDTO.kt        # Món hàng trong giỏ, số lượng, đơn giá
│   │       │   ├── OrderDTO.kt           # Đơn hàng, địa chỉ phòng, trạng thái thanh toán & giao hàng
│   │       │   ├── AddressDTO.kt         # Khách sạn, số phòng, tên khách, số điện thoại
│   │       │   ├── ChatDTO.kt            # Tin nhắn chat, hình ảnh gửi kèm, timestamp
│   │       │   ├── AIMessageModel.kt     # Tin nhắn hội thoại với Gemini AI
│   │       │   ├── AdminModels.kt        # Các model dành riêng cho Admin (Thống kê, Khách sạn, Nhân viên)
│   │       │   └── StaffOrderDTO.kt      # Model danh sách đơn dành riêng cho Staff
│   │       ├── repository/               # Tầng Repository trung gian giữa ViewModel và Retrofit
│   │       │   ├── AIChatRepository.kt   # Gọi API chat AI và nhận diện ảnh
│   │       │   ├── AdminRepository.kt    # Tập hợp toàn bộ hàm gọi API quản trị Admin
│   │       │   ├── StaffRepository.kt    # Gọi API Dashboard, nhận đơn và cập nhật đơn cho Staff
│   │       │   ├── ChatRepository.kt     # Lấy lịch sử chat và gửi tin nhắn
│   │       │   ├── ProductRepository.kt  # Lấy danh sách sản phẩm trang chủ
│   │       │   ├── ProductDetailRepository.kt # Lấy thông tin chi tiết món hàng
│   │       │   └── BlogRepository.kt     # Lấy danh sách bài viết
│   │       ├── viewmodel/                # Tầng ViewModel lưu giữ trạng thái UI qua vòng đời màn hình
│   │       │   ├── HomeViewModel.kt, ProductDetailViewModel.kt
│   │       │   ├── AIChatViewModel.kt, ChatViewModel.kt, BlogViewModel.kt
│   │       │   ├── StaffDashboardViewModel.kt, StaffOrderViewModel.kt, StaffOrderDetailViewModel.kt
│   │       │   ├── AdminDashboardViewModel.kt, AdminStatisticsViewModel.kt, AdminProductViewModel.kt,...
│   │       │   └── Các ViewModelFactory  # Khởi tạo ViewModel có tham số Repository
│   │       ├── adapter/                  # RecyclerView Adapters đổ dữ liệu lên giao diện danh sách
│   │       │   ├── ProductHomeAdapter.kt, ProductImageSliderAdapter.kt
│   │       │   ├── CartAdapter.kt, CheckoutItemAdapter.kt
│   │       │   ├── OrderHistoryAdapter.kt, OrderDetailAdapter.kt, StaffOrderAdapter.kt
│   │       │   ├── ChatAdapter.kt, AIChatAdapter.kt, ReviewAdapter.kt, NotificationAdapter.kt
│   │       │   └── AdminProductAdapter.kt, AdminStatisticsAdapter.kt, AdminHotelAdapter.kt,...
│   │       └── ui/                       # Giao diện người dùng phân theo tính năng
│   │           ├── auth/                 # SplashActivity (điều hướng theo Role), LoginActivity, RegisterActivity
│   │           ├── home/                 # HomeActivity (chứa BottomNav), HomeFragment, ProductDetailFragment, SearchFragment
│   │           ├── cart/                 # CartActivity: Xem giỏ hàng, tăng giảm số lượng, chọn món thanh toán
│   │           ├── checkout/             # CheckoutActivity, AddressSelectionActivity, AddEditAddressActivity
│   │           ├── Order/                # OrderHistoryActivity (quản lý 3 tab trạng thái), OrderDetailActivity
│   │           ├── profile/              # ProfileFragment, EditProfileActivity, ChangePasswordActivity
│   │           ├── chat/                 # chatFragment (chat với shop), AIChatFragment (BottomSheet chat Gemini AI & Camera)
│   │           ├── blog/                 # BlogFragment, blogDetailFragment
│   │           ├── notification/         # NotificationFragment
│   │           ├── staff/                # StaffDashboardActivity, StaffOrderListActivity, StaffOrderDetailActivity
│   │           └── admin/                # 10 Activities quản trị chuyên sâu của Admin (Dashboard, Thống kê, CRUD Khách sạn,...)
```

---

## 4. Phân biệt file mã nguồn dự án quản lý và file sinh tự động

Khi học tập và bảo trì dự án, sinh viên cần phân biệt rõ:

| Nhóm tập tin | Ví dụ | Ý nghĩa & Quy tắc ứng xử |
|---|---|---|
| **Mã nguồn dự án quản lý** (Source Code) | `*.java`, `*.kt`, `*.xml`, `*.sql`, `pom.xml`, `build.gradle` | Là tài sản trí tuệ chính do bạn viết ra. Cần đọc hiểu, quản lý trong Git và sửa đổi khi phát triển tính năng. |
| **Thư mục sinh tự động khi build** (Build Outputs) | `Backend_Midori/target/`, `Midori/build/`, `Midori/app/build/` | Do trình biên dịch (Maven javac / Android Gradle Plugin) tự động sinh ra khi build file `.class`, `.dex`, `.apk`. **Tuyệt đối không viết code vào đây** vì sẽ bị xóa sạch khi gõ `clean`. |
| **Thư mục cấu hình IDE** | `.idea/`, `.gradle/`, `.mvn/`, `local.properties` | Chứa đường dẫn Android SDK máy cá nhân, bộ nhớ cache của Android Studio / IntelliJ IDEA. Không đẩy vào Git. |
| **File dữ liệu tĩnh của hệ thống** | `Backend_Midori/upload/` | Nơi lưu ảnh do người dùng hoặc admin upload lên lúc chạy app. Nếu xóa folder này, ảnh sản phẩm/avatar sẽ bị mất liên kết (HTTP 404). |
