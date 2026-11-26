# 06 — LUỒNG NGHIỆP VỤ XÁC THỰC, PHÂN QUYỀN VÀ QUẢN LÝ PHIÊN (AUTHENTICATION FLOW)

---

## 1. Mục tiêu và Tổng quan Nghiệp vụ

Phân hệ xác thực của Midori Mart chịu trách nhiệm:
1. **Bảo mật danh tính**: Mã hóa một chiều mật khẩu bằng thuật toán **BCrypt** trước khi lưu vào CSDL MySQL.
2. **Quản lý phiên phi trạng thái (Stateless Session)**: Sử dụng cặp mã Token chuẩn **JWT (JSON Web Token)**:
   - **Access Token**: Có hiệu lực trong **15 phút**, dùng để chứng thực mọi HTTP request.
   - **Refresh Token**: Có hiệu lực trong **7 ngày**, dùng để xin cấp lại Access Token mới mà không bắt khách đăng nhập lại.
3. **Phân quyền vai trò (Role-Based Access Control - RBAC)**: Tự động điều hướng đúng giao diện theo 3 vai trò:
   - `ROLE_ADMIN` (roleid = 1) -> Mở `AdminDashboardActivity`.
   - `ROLE_STAFF` (roleid = 2) -> Mở `StaffDashboardActivity`.
   - `ROLE_USER`  (roleid = 3) -> Mở `HomeActivity`.

---

## 2. Sơ đồ tuần tự Khởi động App & Tự động Đăng nhập (Splash Flow)

Khi người dùng mở ứng dụng, [`SplashActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/auth/SplashActivity.kt) được kích hoạt đầu tiên:

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng
    participant Splash as SplashActivity
    participant TM as TokenManager
    participant JWT as Auth0 JWT Decoder
    participant Backend as AuthController (/api/auth/refresh)
    participant Home as HomeActivity / Admin / Staff

    User->>Splash: Mở ứng dụng
    Splash->>Splash: Chạy animation mascot + thanh loading 2.8s
    Splash->>TM: Đọc getAccessToken() & getRefreshToken()
    alt Không có Token trong máy
        Splash->>User: Mở LoginActivity
    else Đã có Token
        Splash->>JWT: isTokenExpiringSoon(accessToken)
        alt Token còn hạn (> 1 phút)
            Splash->>TM: Đọc getUserRole()
            Splash->>Home: Điều hướng theo Role (Admin / Staff / Home)
        else Token sắp hết hạn hoặc đã hết hạn
            Splash->>Backend: Gọi đồng bộ POST /api/auth/refresh (refreshToken)
            alt Refresh thành công (200 OK)
                Backend-->>Splash: Cấp AccessToken mới + Role mới
                Splash->>TM: Lưu token mới vào SharedPreferences
                Splash->>Home: Điều hướng theo Role tương ứng
            else Refresh thất bại (Refresh token hết hạn 7 ngày)
                Splash->>TM: Xóa sạch clearTokens()
                Splash->>User: Mở LoginActivity yêu cầu đăng nhập lại
            end
        end
    end
```

---

## 3. Lần vết từng bước Luồng Đăng nhập (Login Step-by-Step)

### Bước 1: Người dùng thao tác trên màn hình Android
- **File**: [`d:\DACS 3\Midori\app\src\main\java\com\example\dacs3\ui\auth\LoginActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/auth/LoginActivity.kt)
- **Hành động**: Người dùng nhập Email và Password, sau đó bấm nút `btn_login`.
- **Hàm xử lý**: `performLogin()`
  - Kiểm tra rỗng: Email và mật khẩu không được để trống.
  - Hiển thị `loadingBar`.
  - Khởi tạo `LoginRequest(email, password)`.

### Bước 2: Android gửi HTTP Request qua Retrofit
- **File**: [`d:\DACS 3\Midori\app\src\main\java\com\example\dacs3\network\RetrofitClient.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/network/RetrofitClient.kt)
- **Hàm**: `apiService.login(request)`
- **HTTP Request**:
  - `POST http://10.0.2.2:8081/api/auth/login`
  - `Content-Type: application/json`
  - Body: `{"email": "admin@gmail.com", "password": "123"}`

### Bước 3: Backend tiếp nhận tại Controller
- **File**: [`d:\DACS 3\Backend_Midori\src\main\java\com\example\BEDACS3\controller\AuthController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AuthController.java)
- **Hàm**: `login(@RequestBody LoginRequest request)`
- **Logic**: Chuyển giao trực tiếp dữ liệu xuống tầng Service `authService.login(request)`.

### Bước 4: Tầng Service kiểm tra xác thực & Băm mật khẩu
- **File**: [`d:\DACS 3\Backend_Midori\src\main\java\com\example\BEDACS3\Service\impl\AuthServiceImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/impl/AuthServiceImpl.java)
- **Hàm**: `login(LoginRequest request)`
- **Chi tiết thực thi**:
  1. `userRepository.findByEmail(request.getEmail())`: Truy vấn CSDL tìm user theo email. Nếu không thấy -> Trả về `AuthResponse(false, "Email does not exist!")`.
  2. `passwordEncoder.matches(request.getPassword(), userEntity.getPassword())`:
     - So sánh chuỗi mật khẩu thô người dùng vừa nhập với chuỗi băm BCrypt lưu trong CSDL (`$2a$10$...`).
     - Nếu sai mật khẩu -> Trả về `AuthResponse(false, "Incorrect password!")`.
  3. Nếu mật khẩu khớp:
     - Gọi `jwtUtils.generateToken(userEntity.getEmail())`: Tạo Access Token (15 phút).
     - Gọi `jwtUtils.generateRefreshToken(userEntity.getEmail())`: Tạo Refresh Token (7 ngày).
     - Gọi `userRepository.getRoleName(userEntity.getRoleid())`: Lấy tên quyền (ví dụ: `ROLE_ADMIN`, `ROLE_STAFF`, `ROLE_USER`).
     - Đóng gói đối tượng `AuthResponse(true, "Login successful!", userDTO, accessToken, refreshToken, roleName)`.

### Bước 5: Truy vấn CSDL tại tầng Repository
- **File**: [`d:\DACS 3\Backend_Midori\src\main\java\com\example\BEDACS3\Repository\impl\UserRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/UserRepositoryImpl.java)
- **Hàm**: `findByEmail(String email)`
- **SQL Thực thi**:
  ```sql
  SELECT * FROM users WHERE email = ? AND active_status = 1
  ```
- **Hàm lấy vai trò**: `getRoleName(int roleId)`
  ```sql
  SELECT name FROM roles WHERE id = ?
  ```

### Bước 6: Phản hồi về Android & Điều hướng giao diện
- **Tại `LoginActivity.kt`**:
  - Nhận được `AuthResponse` thành công:
  - Lưu vào thiết bị qua `TokenManager`:
    ```kotlin
    tokenManager.saveTokens(response.accessToken, response.refreshToken)
    tokenManager.saveUserRole(response.role)
    tokenManager.saveUserName(response.user.name)
    ```
  - Kiểm tra chuỗi `response.role` để mở màn hình:
    ```kotlin
    val targetClass = when (role.lowercase().trim()) {
        "1", "admin", "role_admin" -> AdminDashboardActivity::class.java
        "2", "staff", "role_staff" -> StaffDashboardActivity::class.java
        else -> HomeActivity::class.java
    }
    startActivity(Intent(this, targetClass))
    finish() // Hủy LoginActivity khỏi BackStack
    ```

---

## 4. Lần vết Luồng Đăng ký tài khoản (Register Flow)

- **Tại `RegisterActivity.kt`**: Người dùng nhập Tên, Email, Số điện thoại và Mật khẩu.
- **Backend xử lý (`AuthServiceImpl.register`)**:
  1. Kiểm tra email đã có người dùng chưa: `userRepository.existsByEmail(request.getEmail())`. Nếu có -> Báo lỗi `Email is already in use!`.
  2. Băm mật khẩu người dùng nhập:
     ```java
     String hashedPassword = passwordEncoder.encode(request.getPassword());
     ```
  3. Mặc định gán quyền người dùng thông thường (`roleid = 3` -> `ROLE_USER`):
     ```java
     newEntity.setRoleid(3);
     ```
  4. Thực thi câu lệnh SQL INSERT:
     ```sql
     INSERT INTO users (name, username, email, password, numberPhone, roleid, active_status, create_at) 
     VALUES (?, ?, ?, ?, ?, 3, 1, NOW())
     ```
  5. Đăng ký thành công -> Android hiển thị thông báo và chuyển người dùng về màn hình Đăng nhập.

---

## 5. Quy tắc Nghiệp vụ quan trọng cần nhớ khi thi vấn đáp

1. **Vì sao phải có Refresh Token?**
   - Nếu chỉ dùng 1 Access Token có hạn rất dài (ví dụ 1 tháng), khi token bị lộ, hacker có thể mạo danh vĩnh viễn.
   - Do đó, chuẩn bảo mật hiện đại thu ngắn Access Token xuống còn **15 phút**. Để tránh người dùng phải nhập lại mật khẩu sau mỗi 15 phút, Refresh Token được dùng để xin vé mới hoàn toàn ngầm.
2. **Mật khẩu lưu trong CSDL là gì?**
   - Không bao giờ lưu mật khẩu dạng văn bản thô (Plain text).
   - Dự án dùng **BCrypt với Salt ngẫu nhiên**. Hai tài khoản có cùng mật khẩu `123456` vẫn sẽ tạo ra 2 chuỗi băm trong database hoàn toàn khác nhau, chống lại kiểu tấn công tra bảng băm sẵn (`Rainbow Table`).
