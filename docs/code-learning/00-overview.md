# 00 — TỔNG QUAN HỆ THỐNG DỰ ÁN MIDORI MART (DACS 3)

---

## 1. Giới thiệu bài toán & Mục tiêu nghiệp vụ

**Midori Mart** là một hệ thống ứng dụng thương mại điện tử phục vụ dịch vụ **In-Room Convenience Mart (Siêu thị tiện ích giao tận phòng khách sạn / resort)**. 

### Bối cảnh nghiệp vụ thực tế:
Khách lưu trú tại các khách sạn/resort đối tác (ví dụ: InterContinental, Hyatt Regency,...) có nhu cầu mua sắm thực phẩm, đồ uống, nhu yếu phẩm ban đêm hoặc trong kỳ nghỉ mà không muốn ra ngoài. Thông qua ứng dụng di động:
- **Khách hàng (User)**: Chọn khách sạn mình đang ở, nhập số phòng, họ tên, xem danh mục hàng hóa còn hàng trong kho, thêm vào giỏ hàng, nhận tư vấn tự động từ trợ lý AI hoặc chat trực tiếp với nhân viên, đặt hàng và chọn thanh toán (COD, ZaloPay Sandbox, Thẻ VISA).
- **Nhân viên phục vụ (Staff)**: Sử dụng giao diện điều phối đơn hàng riêng biệt trên app để nhận đơn ("claim order"), chuẩn bị hàng và giao tận phòng hoặc quầy lễ tân khách sạn.
- **Quản trị viên (Admin)**: Quản lý toàn bộ danh mục sản phẩm, kho hàng, khách sạn đối tác, tài khoản nhân viên/khách hàng, bài viết blog, thống kê doanh thu đa chiều (theo giờ, ngày, tuần, tháng, năm) và chat hỗ trợ khách hàng theo thời gian thực.

---

## 2. Công nghệ thực tế trong toàn bộ dự án

Dự án được xây dựng theo mô hình **Client - Server (Mobile Client & RESTful Backend API)**. Toàn bộ các công nghệ được đối chiếu trực tiếp từ mã nguồn thực tế:

| Tầng / Thành phần | Công nghệ / Thư viện | Phiên bản / Cấu hình thực tế | Ghi chú & Mục đích sử dụng |
|---|---|---|---|
| **Mobile OS** | Android Native | `minSdk 28`, `targetSdk 34`, `compileSdk 36` | Nền tảng di động Android |
| **Ngôn ngữ Mobile** | Kotlin | `jvmTarget = '11'`, Kotlin Gradle Plugin | Ngôn ngữ hiện đại, an toàn kiểu (`null-safety`) |
| **Kiến trúc Android** | MVVM | `ViewModel`, `LiveData`, `Repository Pattern` | Tách biệt giao diện (UI) và xử lý dữ liệu |
| **Giao diện Android** | ViewBinding + DataBinding + Material 3 | XML Layouts, ConstraintLayout, RecyclerView | Quản lý view an toàn bộ nhớ, tránh `findViewById` |
| **Animation UI** | Lottie + NafisBottomNav | `com.airbnb.android:lottie:6.4.0` | Hiệu ứng chuyển động mượt mà, thanh điều hướng đáy |
| **Mạng (Network)** | Retrofit 2 + OkHttp 3 | `retrofit2:2.9.0`, `logging-interceptor:4.12.0` | Gọi REST API, đính kèm Token và tự động Refresh Token ngầm |
| **Xử lý ảnh** | Bumptech Glide | `glide:4.16.0` | Tải và cache ảnh sản phẩm, ảnh đại diện, banner |
| **Thời gian thực** | WebSocket STOMP | `StompProtocolAndroid:1.6.6` + `RxJava2` | Kênh chat trực tiếp 2 chiều giữa Admin và Khách hàng |
| **Giải mã Token** | Auth0 JWTDecode | `com.auth0.android:jwtdecode:2.0.2` | Đọc thời gian hết hạn (`exp`) và thông tin token trên máy khách |
| **Backend Framework**| Spring Boot | Version 4.0.2 (Spring MVC / Jakarta EE) | Máy chủ ứng dụng RESTful API chạy cổng `8081` |
| **Ngôn ngữ Backend** | Java 17 | JDK 17 LTS | Nền tảng thực thi backend mạnh mẽ |
| **Bảo mật Backend** | Spring Security 6 + JJWT | `jjwt-api:0.11.5`, `BCryptPasswordEncoder` | Lọc request bằng JWT Filter, mã hóa mật khẩu một chiều |
| **Tầng dữ liệu (ORM/DB)**| **Raw JDBC** (Không dùng JPA Hibernate) | `java.sql.Connection`, `PreparedStatement`, `ResultSet` | Tối ưu hóa truy vấn SQL nguyên bản, kiểm soát transaction thủ công |
| **Hệ quản trị CSDL** | MySQL Server | MySQL 8.0, Database name: `midorimart` | Lưu trữ toàn bộ 16 bảng dữ liệu quan hệ |
| **Trí tuệ nhân tạo (AI)**| Google Gemini 2.5 Flash | REST API `gemini-2.5-flash:generateContent` | RAG Chatbot tư vấn sản phẩm & Nhận diện sản phẩm qua ảnh camera |
| **Cổng thanh toán** | ZaloPay Sandbox & VISA Gateway | ZaloPay v2 API (HMAC-SHA256) & Visa Simulation | Xử lý thanh toán số trực tuyến |

---

## 3. Kiến trúc tổng thể hệ thống

Hệ thống hoạt động theo mô hình 3 tầng phân tán:

```mermaid
graph TD
    subgraph "CLIENT TIER (Android App - Kotlin MVVM)"
        UI[View Layer: Activity / Fragment / Dialog]
        VM[ViewModel Layer: LiveData / UiState]
        REPO_A[Repository Layer: App Cache / State]
        NET[Network Layer: RetrofitClient + OkHttp Interceptor]
        WS_C[SocketManager: STOMP Client over OkHttp]
    end

    subgraph "SERVER TIER (Spring Boot REST Backend - Port 8081)"
        SEC[Security Filter: JwtAuthFilter & SecurityConfig]
        CTRL[Controller Layer: REST Endpoints]
        SRV[Service Layer: Business Logic]
        GEMINI[GeminiService: Gemini 2.5 Flash AI Engine]
        WS_S[WebSocket Message Broker: StompEndpoint /ws-chat]
        REPO_B[Repository Layer: Raw JDBC PreparedStatement]
    end

    subgraph "DATA & EXTERNAL SERVICES TIER"
        DB[(MySQL Database: midorimart)]
        ZALO[ZaloPay Sandbox Gateway API v2]
        GEMINI_API[Google Generative AI Cloud API]
    end

    UI -->|Quan sát LiveData / Phát sinh Event| VM
    VM -->|Gọi Coroutine / Suspend fun| REPO_A
    REPO_A -->|Gọi API Interface| NET
    UI -.->|Đăng ký kênh chat| WS_C

    NET -->|HTTP Request + Bearer JWT| SEC
    WS_C <==>|WebSocket WSS connection| WS_S

    SEC -->|Token hợp lệ| CTRL
    CTRL -->|Điều phối nghiệp vụ| SRV
    SRV -->|RAG Context & Multimodal Query| GEMINI
    GEMINI <-->|REST HTTPS| GEMINI_API
    SRV -->|Query / Insert / Update| REPO_B
    CTRL -.->|Tạo đơn ZaloPay| ZALO

    REPO_B <-->|JDBC TCP:3306 Connection| DB
    WS_S -.->|Bắn tin nhắn tới Topic| WS_C
```

---

## 4. Ba phân hệ người dùng (Role-Based Actors)

Hệ sinh thái Midori Mart chia rõ ràng quyền hạn dựa trên trường `roleid` trong bảng `users`:

```text
[Bảng roles trong Database]:
├── ID 1: ROLE_ADMIN (Quản trị viên toàn quyền)
├── ID 2: ROLE_STAFF (Nhân viên phục vụ / giao hàng)
└── ID 3: ROLE_USER  (Khách hàng lưu trú)
```

1. **Khách hàng (`ROLE_USER` / roleid = 3)**:
   - Đăng ký tài khoản, đăng nhập nhận cặp Access Token (15 phút) & Refresh Token (7 ngày).
   - Duyệt sản phẩm theo danh mục (`categories`), xem chi tiết, danh sách hình ảnh slider, đánh giá từ khách hàng khác.
   - Thêm vào giỏ hàng (`cart`), chọn phòng nhận hàng theo khách sạn (`hotels` + `room_number`).
   - Đặt hàng: Thanh toán nhận hàng (COD), ZaloPay QR/App, Thẻ tín dụng quốc tế (VISA).
   - Theo dõi trạng thái đơn qua 3 tab: Chờ xử lý (`pending`/`confirmed`/`preparing`), Đang giao (`delivering`/`delivered_to_reception`), Hoàn thành (`completed`).
   - Trò chuyện với nhân viên qua khung Chat STOMP WebSocket.
   - Nhờ trợ lý AI Midori tư vấn giỏ hàng bằng văn bản hoặc chụp ảnh quét sản phẩm bằng Camera.

2. **Nhân viên (`ROLE_STAFF` / roleid = 2)**:
   - Dashboard hiển thị các chỉ số công việc theo thời gian thực: Đơn mới cần nhận, Đơn đang chuẩn bị, Đơn đang giao, Đơn đã hoàn tất.
   - Nhận đơn hàng ("Claim Order") để gán `staff_id` của mình vào đơn.
   - Cập nhật trạng thái giao hàng: từ `confirmed` -> `preparing` -> `delivering` -> `delivered_to_reception` -> `completed`.
   - Xem chi tiết từng món đồ khách gọi và số phòng khách sạn cần mang tới.

3. **Quản trị viên (`ROLE_ADMIN` / roleid = 1)**:
   - Xem bảng điều khiển doanh thu tổng thể, số đơn, số khách hàng, số khách sạn đối tác.
   - Phân tích thống kê: Doanh thu theo giờ trong ngày, theo ngày, tuần, tháng, năm; Top 10 sản phẩm bán chạy nhất; Cơ cấu trạng thái đơn hàng.
   - Quản trị toàn diện (CRUD): Khách sạn, Nhân viên, Khách hàng, Danh mục, Sản phẩm (hỗ trợ upload đa ảnh), Bài viết Blog tin tức.
   - Hộp thư hỗ trợ khách hàng tập trung: Xem danh sách hội thoại, chat trả lời tức thời qua WebSocket.

---

## 5. Điểm đặc sắc về mặt kỹ thuật cần lưu ý khi báo cáo

1. **Kiểm soát giao dịch chặt chẽ bằng Raw JDBC (Transaction Control)**:
   - Không phụ thuộc vào Hibernate tự động sinh câu truy vấn khó đoán. Dự án dùng `conn.setAutoCommit(false)`, câu lệnh khóa bi quan `SELECT ... FOR UPDATE` để chống bán vượt kho (overselling), trừ số lượng hàng trong kho `quantity = quantity - ?`, thêm đơn hàng, thêm chi tiết đơn và xóa giỏ hàng trong **duy nhất một Transaction**. Nếu xảy ra lỗi, toàn bộ được `conn.rollback()`.
2. **Cơ chế Silent Refresh Token tự động**:
   - Khi Access Token hết hạn (15 phút), tầng OkHttp Interceptor phía Android tự động chặn lỗi HTTP `401/403`, giữ nguyên luồng của User, gửi `POST /api/auth/refresh` bằng Refresh Token (7 ngày). Khi nhận được Access Token mới, app tự động đính kèm và gửi lại Request cũ mà người dùng không hề bị gián đoạn hay văng ra màn hình đăng nhập.
3. **Tích hợp Generative AI theo mô hình RAG (Retrieval-Augmented Generation)**:
   - Chatbot không trả lời vu vơ theo dữ liệu mặc định của AI mà được nạp toàn bộ danh mục hàng hóa còn hàng thực tế trong database Midori Mart (`repository.getAllProducts()`) vào System Prompt trước khi gọi Gemini 2.5 Flash.
   - Chức năng nhận diện sản phẩm đa phương thức (Multimodal Vision): Nhận mảng byte ảnh chụp từ camera Android, đưa vào mô hình Gemini cùng danh sách ID & tên hàng để tự động nhận diện sản phẩm trong ảnh.
4. **WebSocket STOMP Full-Duplex**:
   - Khác với cơ chế kéo dữ liệu truyền thống (polling), chat hỗ trợ sử dụng giao thức STOMP trên nền WebSocket kết hợp RxJava2, đảm bảo tin nhắn phản hồi từ Admin tới Client và ngược lại có độ trễ mili-giây.
