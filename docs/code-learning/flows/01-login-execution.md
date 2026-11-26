# 01 — PHÂN TÍCH LUỒNG THỰC THI: ĐĂNG NHẬP & QUẢN LÝ PHIÊN (LOGIN EXECUTION)

---

## Phần A — Thao tác khởi đầu

1. **Màn hình hiện tại**: [`LoginActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/auth/LoginActivity.kt).
2. **Thao tác người dùng**:
   - Nhập chuỗi email vào ô `edtEmail` (ví dụ: `admin@gmail.com`).
   - Nhập chuỗi mật khẩu vào ô `edtPassword` (ví dụ: `123456`).
   - Nhấn nút **"Đăng nhập"** (`btnLogin`).
3. **View nhận sự kiện**: `binding.btnLogin` (loại `AppCompatButton` hoặc `MaterialButton`).
4. **Điểm đăng ký sự kiện**: Trong hàm `onCreate()` tại dòng 36–68 của [`LoginActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/auth/LoginActivity.kt):
   ```kotlin
   binding.btnLogin.setOnClickListener { ... }
   ```
5. **Function xử lý đầu tiên**: `performLogin(email, password)` tại dòng 75.
6. **Điều kiện để hàm được gọi**:
   - `email.isNotEmpty()` và `password.isNotEmpty()` (nếu rỗng -> Báo `Toast: "Please enter all information"`).
   - `email.endsWith("@gmail.com")` (nếu sai đuôi -> Báo `Toast: "Email must end with @gmail.com"`).
   - `password.length >= 6` (nếu < 6 ký tự -> Báo `Toast: "Password must be at least 6 characters"`).

---

## Phần B — Call Stack và Thứ tự Thực thi

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1** | `LoginActivity.kt:36` | `LoginActivity` | `setOnClickListener` | Hệ điều hành Android khi user chạm nút `btnLogin` | Đọc dữ liệu từ View, validate form |
| **2** | `LoginActivity.kt:75` | `LoginActivity` | `performLogin(email, pass)` | Bước 1 sau khi validate thành công | Mở Coroutine scope để gọi mạng bất đồng bộ |
| **3** | `RetrofitClient.kt:25` | `RetrofitClient` | `getInstance(context)` | `performLogin` dòng 80 | Khởi tạo / lấy singleton Retrofit ApiService |
| **4** | `ApiService.kt:37` | `ApiService` (Interface) | `login(request)` | `performLogin` dòng 80 | Gửi HTTP POST tới server qua mạng TCP |
| **5** | `AuthController.java:23` | `AuthController` | `login(request)` | Spring MVC DispatcherServlet | Nhận JSON Body từ client, chuyển tiếp xuống Service |
| **6** | `AuthServiceImpl.java:26` | `AuthServiceImpl` | `login(request)` | `AuthController` dòng 24 | Nghiệp vụ kiểm tra tồn tại, đối soát mật khẩu BCrypt, sinh Token |
| **7** | `UserRepositoryImpl.java:33` | `UserRepositoryImpl` | `findByEmail(email)` | `AuthServiceImpl` dòng 29 | Thực thi câu SQL SELECT tìm user trong CSDL MySQL |
| **8** | `DatabaseDA.java:13` | `DatabaseDA` | `getConnection()` | `UserRepositoryImpl` dòng 35 | Mở kết nối JDBC tới MySQL `jdbc:mysql://localhost:3306/midorimart` |
| **9** | `UserRepositoryImpl.java:95` | `UserRepositoryImpl` | `getRoleName(roleId)` | `AuthServiceImpl` dòng 62 | Thực thi câu SQL SELECT lấy tên quyền từ bảng `roles` |
| **10** | `JwtUtils.java:24` | `JwtUtils` | `generateToken(email)` | `AuthServiceImpl` dòng 56 | Ký số thuật toán HMAC-SHA256 sinh Access Token (15 phút) |
| **11** | `JwtUtils.java:52` | `JwtUtils` | `generateRefreshToken(email)`| `AuthServiceImpl` dòng 59 | Ký số thuật toán HMAC-SHA256 sinh Refresh Token (7 ngày) |
| **12** | `LoginActivity.kt:82` | `LoginActivity` | `response.isSuccessful` | Callback luồng Main của Coroutine | Nhận kết quả từ server, lưu Token và chuyển màn hình |

---

## Phần C — Giải thích Code theo Từng Dòng Thực tế

### 1. Tại Android Client ([`LoginActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/auth/LoginActivity.kt))

```kotlin
// Dòng 75-81
private fun performLogin(email: String, pass: String) {
    lifecycleScope.launch {
        try {
            val request = LoginRequest(email, pass)
            val response = RetrofitClient.getInstance(this@LoginActivity).login(request)
```
- `lifecycleScope.launch`: Tạo một Coroutine gắn chặt với vòng đời của `LoginActivity`. Nếu người dùng ấn nút Back thoát app giữa chừng, tác vụ mạng sẽ tự hủy để tránh rò rỉ bộ nhớ.
- `val request = LoginRequest(email, pass)`: Khởi tạo đối tượng DTO chứa 2 trường `email` và `password`.
- `RetrofitClient.getInstance(this@LoginActivity).login(request)`: Gọi hàm `suspend` qua Retrofit. Dòng này tạm ngưng luồng Coroutine cho đến khi máy chủ phản hồi mà **không khóa (block) luồng giao diện UI Thread**.

---

### 2. Tại Backend Controller ([`AuthController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AuthController.java))

```java
// Dòng 21-26
@PostMapping("/login")
public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
    AuthResponse response = authService.login(request);
    return ResponseEntity.ok(response);
}
```
- `@PostMapping("/login")`: Lắng nghe phương thức HTTP `POST` tại URL `/api/auth/login`.
- `@RequestBody LoginRequest request`: Jackson ObjectMapper tự động phân tích chuỗi JSON gửi lên và gán vào các thuộc tính `email`, `password` của đối tượng `LoginRequest`.
- `authService.login(request)`: Ủy quyền xử lý logic cho tầng Service.
- `ResponseEntity.ok(response)`: Trả về mã HTTP `200 OK` bọc lấy đối tượng `AuthResponse`.

---

### 3. Tại Backend Service ([`AuthServiceImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/impl/AuthServiceImpl.java))

```java
// Dòng 26-44
public AuthResponse login(LoginRequest request) {
    UserEntity userEntity = userRepository.findByEmail(request.getEmail());
    if (userEntity == null) {
        return new AuthResponse(false, "Email does not exist!", null, null, null, null);
    }

    if (passwordEncoder.matches(request.getPassword(), userEntity.getPassword())) {
```
- `userRepository.findByEmail(request.getEmail())`: Tìm tài khoản trong database.
- `if (userEntity == null)`: Kiểm tra tài khoản có tồn tại không. Nếu không -> Ngắt ngay lập tức và trả về thông báo lỗi.
- `passwordEncoder.matches(...)`: Lấy mật khẩu thô người dùng vừa gõ (ví dụ: `"123456"`) đem so khớp với chuỗi băm BCrypt lưu trong CSDL (`"$2a$10$e1v..."`). BCrypt tự động trích xuất Salt từ chuỗi băm để kiểm tra tính hợp lệ mà không cần giải mã ngược mật khẩu.

```java
// Dòng 55-72
        String accessToken = jwtUtils.generateToken(userEntity.getEmail());
        String refreshToken = jwtUtils.generateRefreshToken(userEntity.getEmail());
        String roleName = userRepository.getRoleName(userEntity.getRoleid());

        return new AuthResponse(true, "Login successful!", userDTO, accessToken, refreshToken, roleName);
    }
    return new AuthResponse(false, "Incorrect password!", null, null, null, null);
```
- Khi mật khẩu khớp:
  - Sinh `accessToken` (hạn 15 phút).
  - Sinh `refreshToken` (hạn 7 ngày).
  - Lấy tên quyền từ mã ID (ví dụ: `roleid = 1` -> `"ROLE_ADMIN"`).
  - Trả về đối tượng `AuthResponse` với cờ `success = true`.
- Nếu mật khẩu không khớp: Chạy xuống dòng 75 -> Trả về `AuthResponse` với cờ `success = false` và thông báo `"Incorrect password!"`.

---

### 4. Tại Backend Database Repository ([`UserRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/UserRepositoryImpl.java))

```java
// Dòng 33-55
public UserEntity findByEmail(String email) {
    String sql = "SELECT * FROM users WHERE email = ? AND active_status = 1";
    try (Connection conn = DatabaseDA.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, email);
        try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                UserEntity u = new UserEntity();
                u.setId(rs.getInt("id"));
                u.setName(rs.getString("name"));
                u.setEmail(rs.getString("email"));
                u.setPassword(rs.getString("password"));
                u.setRoleid(rs.getInt("roleid"));
                u.setActive_status(rs.getInt("active_status"));
                return u;
            }
        }
    }
    return null;
}
```
- `ps.setString(1, email)`: Gán tham số vào dấu `?` một cách an toàn, chống SQL Injection.
- `AND active_status = 1`: Chỉ cho phép những tài khoản chưa bị Admin khóa đăng nhập.

---

## Phần D — Truy vết Dữ liệu (Data Trace)

| Vị trí | Dữ liệu đầu vào | Xử lý | Dữ liệu đầu ra |
|---|---|---|---|
| **Android View** | Người dùng gõ text | Đọc `edtEmail.text` & `edtPassword.text`, cắt khoảng trắng thừa | `email="admin@gmail.com"`, `pass="123456"` |
| **Android Network** | 2 chuỗi String | Đóng gói thành `LoginRequest` object, Retrofit serialize thành JSON | `{"email":"admin@gmail.com","password":"123456"}` |
| **Backend Controller** | Chuỗi JSON trên HTTP Body | Jackson nạp vào `LoginRequest request` | `request.getEmail() = "admin@gmail.com"` |
| **Backend Service** | `LoginRequest` | Gọi `userRepository.findByEmail` | `UserEntity(id=1, email="admin@gmail.com", roleid=1)` |
| **Database Query** | Tham số `? = "admin@gmail.com"` | Quét chỉ mục Unique index trên cột `email` bảng `users` | 1 dòng dữ liệu bản ghi |
| **Backend Security**| `userEntity.getEmail()` | Ký số bí mật bằng thư viện JJWT | 2 chuỗi token: `eyJhbGci...` |
| **HTTP Response** | `AuthResponse` Java Object | Spring chuyển thành JSON trả về client | `{"success":true,"token":"...","refreshToken":"...","role":"ROLE_ADMIN"}` |
| **Android View** | JSON Response | `TokenManager` lưu vào `SharedPreferences`, đọc `role` để điều hướng | Mở `AdminDashboardActivity` |

---

## Phần E — Xử lý Database

1. **Khởi tạo thao tác**: `AuthServiceImpl.login()` gọi `userRepository.findByEmail()`.
2. **File truy vấn**: [`UserRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/UserRepositoryImpl.java).
3. **Thư viện thực thi**: Raw JDBC thuần (`java.sql.PreparedStatement`).
4. **Câu lệnh SQL trích nguyên văn**:
   ```sql
   SELECT * FROM users WHERE email = ? AND active_status = 1;
   SELECT name FROM roles WHERE id = ?;
   ```
5. **Bảng bị tác động**: Chỉ đọc (`READ`) trên 2 bảng: `users` và `roles`. Không có thao tác ghi dữ liệu.
6. **Ràng buộc liên quan**: Cột `email` là `UNIQUE`, cột `roleid` là khóa ngoại (`FOREIGN KEY`) tham chiếu đến `roles.id`.

---

## Phần F — Luồng quay về Giao diện & Điều hướng

Sau khi Android nhận được kết quả tại dòng 82 của [`LoginActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/auth/LoginActivity.kt):

```kotlin
// Dòng 92-135
val token = authResponse.token
val refToken = authResponse.refreshToken
val role = authResponse.role ?: "user"
tokenManager.saveUserRole(role)
tokenManager.saveTokens(token, refToken ?: "")

val targetActivity = when (role.lowercase().trim()) {
    "1", "admin", "role_admin" -> AdminDashboardActivity::class.java
    "2", "staff", "role_staff" -> StaffDashboardActivity::class.java
    else -> HomeActivity::class.java
}
val intent = Intent(this@LoginActivity, targetActivity)
startActivity(intent)
finish() // Đóng LoginActivity để khách bấm nút Back không bị quay lại trang đăng nhập
```

---

## Phần G — Các Nhánh Lỗi và Trường hợp Ngoại lệ

| Trường hợp lỗi | Điều kiện kích hoạt trong code | Nơi xử lý | Hành vi chương trình |
|---|---|---|---|
| **Email hoặc pass rỗng** | `email.isEmpty() \|\| password.isEmpty()` | `LoginActivity.kt:40` | Không gửi request, hiện Toast báo lỗi |
| **Email sai định dạng** | `!email.endsWith("@gmail.com")` | `LoginActivity.kt:49` | Không gửi request, hiện Toast bắt buộc đuôi @gmail.com |
| **Mật khẩu dưới 6 ký tự** | `password.length < 6` | `LoginActivity.kt:58` | Không gửi request, hiện Toast cảnh báo |
| **Email không tồn tại** | `userEntity == null` | `AuthServiceImpl.java:31` | Server trả `200 OK` nhưng `success=false, message="Email does not exist!"`. Android hiện Toast thông báo |
| **Sai mật khẩu** | `!passwordEncoder.matches(...)` | `AuthServiceImpl.java:75` | Server trả `success=false, message="Incorrect password!"`. Android hiện Toast |
| **Tài khoản bị khóa** | `active_status = 0` trong MySQL | `UserRepositoryImpl.java:34` | Câu SQL trả về rỗng -> Server báo `Email does not exist!` (chặn đăng nhập) |
| **Mất kết nối mạng / Server tắt** | Khối `catch (e: Exception)` | `LoginActivity.kt:152` | Bắt ngoại lệ mạng, hiện `Toast: "Network error: ..."` |

---

## Phần H — Tóm tắt Cách Tự Lần Code

- **Mở file đầu tiên**: [`Midori/app/src/main/java/com/example/dacs3/ui/auth/LoginActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/auth/LoginActivity.kt).
- **Đặt Breakpoint 1**: Dòng 36 (`binding.btnLogin.setOnClickListener`).
- **Đặt Breakpoint 2**: Dòng 80 (`RetrofitClient.getInstance(...).login(request)`).
- **Mở Backend**: [`Backend_Midori/src/main/java/com/example/BEMidori/controller/AuthController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AuthController.java).
- **Đặt Breakpoint 3**: Dòng 23 (`authService.login(request)`).
- **Mở Service**: [`Backend_Midori/src/main/java/com/example/BEMidori/Service/impl/AuthServiceImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/impl/AuthServiceImpl.java) tại dòng 42 (`passwordEncoder.matches`).
- **Câu hỏi ôn tập thi vấn đáp**:
  - *"Vì sao sau khi đăng nhập thành công ta phải gọi `finish()` ở LoginActivity?"*
  - **Trả lời**: Để hủy LoginActivity ra khỏi BackStack. Nếu không gọi `finish()`, khi người dùng đang ở Home bấm phím Back trên điện thoại, app sẽ quay lại màn hình Login gây trải nghiệm người dùng sai lệch.
