# 13 — LỘ TRÌNH TỰ HỌC CODE TỪ DỄ ĐẾN KHÓ (LEARNING ROADMAP)

---

## 1. Lộ trình tổng quan 8 Giai đoạn (Learning Roadmap Overview)

Để không bị ngợp trước hàng chục nghìn dòng code của cả Android và Backend, sinh viên nên tiếp cận source code theo lộ trình tăng dần độ phức tạp:

```text
GIAI ĐOẠN 1: CSDL & Mô hình dữ liệu (MySQL & Entity)
       ↓
GIAI ĐOẠN 2: Khởi động App, Đăng nhập & Token (Splash & Auth)
       ↓
GIAI ĐOẠN 3: Tầng Mạng Android & Silent Refresh Token
       ↓
GIAI ĐOẠN 4: Giao diện Khách hàng (Sản phẩm, Chi tiết & Giỏ hàng)
       ↓
GIAI ĐOẠN 5: Tầng Backend Cốt lõi (Security Filter & Raw JDBC)
       ↓
GIAI ĐOẠN 6: Luồng Đặt hàng, Transaction ACID & Cổng thanh toán
       ↓
GIAI ĐOẠN 7: Phân hệ Nhân viên & Thống kê Quản trị viên
       ↓
GIAI ĐOẠN 8: Tích hợp Nâng cao (Gemini AI RAG & WebSocket STOMP)
```

---

## Giai đoạn 1: Hiểu CSDL và Thiết lập Môi trường

### 🎯 Mục tiêu:
Nắm chắc 16 bảng CSDL, quan hệ khóa ngoại, hiểu cách Spring Boot kết nối MySQL.
### 📂 Các file cần đọc theo thứ tự:
1. [`Backend_Midori/midorimart.sql`](file:///d:/DACS%203/Backend_Midori/midorimart.sql): Đọc cấu trúc bảng `users`, `roles`, `hotels`, `products`, `orders`.
2. [`Backend_Midori/src/main/resources/application.properties`](file:///d:/DACS%203/Backend_Midori/src/main/resources/application.properties): Xem cổng chạy (8081).
3. [`Backend_Midori/src/main/java/com/example/BEMidori/Database/DatabaseDA.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Database/DatabaseDA.java): Xem thông tin chuỗi kết nối JDBC.
### ❓ Câu hỏi tự kiểm tra:
1. Vì sao bảng `roles` có 3 dòng dữ liệu và mỗi dòng tương ứng với ai?
2. Bảng `address` liên kết với bảng `hotels` qua cột nào và dùng để làm gì?
### ✍️ Bài tập nhỏ:
Mở MySQL Workbench hoặc phpMyAdmin, chạy thử lệnh `SELECT * FROM users WHERE roleid = 1;` và xem mật khẩu của tài khoản Admin được lưu dưới dạng chuỗi gì.

---

## Giai đoạn 2: Khởi động App, Xác thực & Phân quyền

### 🎯 Mục tiêu:
Hiểu cách Android khởi động, kiểm tra token và điều hướng theo 3 vai trò.
### 📂 Các file cần đọc theo thứ tự:
1. [`Midori/app/src/main/java/com/example/dacs3/Token/TokenManager.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/Token/TokenManager.kt)
2. [`Midori/app/src/main/java/com/example/dacs3/ui/auth/SplashActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/auth/SplashActivity.kt)
3. [`Midori/app/src/main/java/com/example/dacs3/ui/auth/LoginActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/auth/LoginActivity.kt)
4. [`Backend_Midori/src/main/java/com/example/BEMidori/controller/AuthController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AuthController.java)
5. [`Backend_Midori/src/main/java/com/example/BEMidori/Service/impl/AuthServiceImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/impl/AuthServiceImpl.java)
### ❓ Câu hỏi tự kiểm tra:
1. Trong `SplashActivity.kt`, thư viện `Auth0 JWT` dùng hàm nào để kiểm tra token sắp hết hạn?
2. Khi đăng nhập thành công với vai trò nhân viên (`ROLE_STAFF`), Activity nào được mở ra?

---

## Giai đoạn 3: Tầng Mạng & Cơ chế Tự Refresh Token ngầm

### 🎯 Mục tiêu:
Hiểu cách Retrofit gửi request kèm Bearer token và cách OkHttp Interceptor bắt lỗi 401/403.
### 📂 Các file cần đọc theo thứ tự:
1. [`Midori/app/src/main/java/com/example/dacs3/api/ApiService.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/api/ApiService.kt)
2. [`Midori/app/src/main/java/com/example/dacs3/network/RetrofitClient.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/network/RetrofitClient.kt)
3. [`Backend_Midori/src/main/java/com/example/BEMidori/security/JwtAuthFilter.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/security/JwtAuthFilter.java)
4. [`Backend_Midori/src/main/java/com/example/BEMidori/security/JwtUtils.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/security/JwtUtils.java)
### ❓ Câu hỏi tự kiểm tra:
1. Vì sao trong `RetrofitClient.kt` phải dùng khối `synchronized(lock)` khi refresh token?
2. Nếu không có `authInterceptor`, người dùng sẽ gặp hiện tượng gì sau mỗi 15 phút dùng app?

---

## Giai đoạn 4: Luồng Giao diện Khách hàng & Giỏ hàng

### 🎯 Mục tiêu:
Hiểu cách ViewBinding, ViewModel, LiveData và RecyclerView phối hợp đổ dữ liệu sản phẩm.
### 📂 Các file cần đọc theo thứ tự:
1. [`Midori/app/src/main/java/com/example/dacs3/ui/home/HomeActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/HomeActivity.kt)
2. [`Midori/app/src/main/res/navigation/nav_thuysinh.xml`](file:///d:/DACS%203/Midori/app/src/main/res/navigation/nav_thuysinh.xml)
3. [`Midori/app/src/main/java/com/example/dacs3/ui/home/HomeFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/HomeFragment.kt) & `HomeViewModel.kt`
4. [`Midori/app/src/main/java/com/example/dacs3/ui/home/ProductDetailFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/ProductDetailFragment.kt)
5. [`Midori/app/src/main/java/com/example/dacs3/ui/cart/CartActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/cart/CartActivity.kt)
### ✍️ Bài tập nhỏ:
Lần theo sự kiện khi bấm nút "+" tăng số lượng trong giỏ hàng: Sự kiện đi từ `CartAdapter` qua `CartActivity`, gửi API `PUT /api/cart/update`, xuống `CartController` và `CartRepositoryImpl` chạy câu SQL nào?

---

## Giai đoạn 5: Tầng Backend Cốt lõi & Phân quyền Bảo mật

### 🎯 Mục tiêu:
Hiểu cơ chế bảo vệ máy chủ bằng Spring Security 6 và cách các tầng gọi nhau.
### 📂 Các file cần đọc theo thứ tự:
1. [`Backend_Midori/src/main/java/com/example/BEMidori/security/SecurityConfig.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/security/SecurityConfig.java)
2. [`Backend_Midori/src/main/java/com/example/BEMidori/controller/productController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/productController.java)
3. [`Backend_Midori/src/main/java/com/example/BEMidori/Service/impl/productHomeSeviceImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/impl/productHomeSeviceImpl.java)
4. [`Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/productRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/productRepositoryImpl.java)

---

## Giai đoạn 6: Đặt hàng, Giao dịch ACID & Cổng thanh toán (Điểm 10 Đồ án)

### 🎯 Mục tiêu:
Nắm vững kỹ thuật lập trình giao dịch JDBC, khóa kho bi quan `FOR UPDATE`, thanh toán ZaloPay Sandbox.
### 📂 Các file cần đọc theo thứ tự:
1. [`Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt)
2. [`Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java)
3. [`Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java) (Đọc kỹ hàm `placeOrder`)
4. [`Backend_Midori/src/main/java/com/example/BEMidori/Config/HMACUtil.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Config/HMACUtil.java) & `ZaloPayConfig.java`
### ❓ Câu hỏi thi vấn đáp giảng viên:
- *"Tại sao lại dùng `SELECT ... FOR UPDATE` khi đặt hàng mà không dùng `SELECT` thông thường?"*
  - **Trả lời**: Để khóa dòng sản phẩm đó lại trong CSDL trong suốt thời gian giao dịch đang diễn ra. Ngăn chặn 2 khách hàng cùng đặt món hàng cuối cùng cùng lúc dẫn đến số lượng tồn kho bị âm!

---

## Giai đoạn 7: Phân hệ Nhân viên & Thống kê Quản trị viên

### 🎯 Mục tiêu:
Hiểu luồng điều phối đơn hàng thực tế của Staff và khả năng phân tích kinh doanh của Admin.
### 📂 Các file cần đọc theo thứ tự:
1. [`Midori/app/src/main/java/com/example/dacs3/ui/staff/StaffDashboardActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/staff/StaffDashboardActivity.kt)
2. [`Backend_Midori/src/main/java/com/example/BEMidori/controller/StaffController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/StaffController.java)
3. [`Midori/app/src/main/java/com/example/dacs3/ui/admin/AdminStatisticsActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/admin/AdminStatisticsActivity.kt)
4. [`Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/AdminStatisticsRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/AdminStatisticsRepositoryImpl.java)

---

## Giai đoạn 8: Tích hợp Nâng cao (Gemini 2.5 Flash & WebSocket)

### 🎯 Mục tiêu:
Giải thích được mô hình RAG Chatbot, nhận diện hình ảnh đa phương thức và cơ chế chat trực tiếp STOMP.
### 📂 Các file cần đọc theo thứ tự:
1. [`Backend_Midori/src/main/java/com/example/BEMidori/Service/GeminiService.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/GeminiService.java)
2. [`Midori/app/src/main/java/com/example/dacs3/ui/chat/AIChatFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/chat/AIChatFragment.kt)
3. [`Backend_Midori/src/main/java/com/example/BEMidori/Config/WebSocketConfig.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Config/WebSocketConfig.java)
4. [`Midori/app/src/main/java/com/example/dacs3/network/SocketManager.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/network/SocketManager.kt)
