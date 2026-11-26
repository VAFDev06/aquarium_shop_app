# 03 — KIẾN TRÚC VÀ CÁC THÀNH PHẦN BACKEND (SPRING BOOT & RAW JDBC)

---

## 1. Mô hình phân tầng kiến trúc Backend

Backend Midori Mart được xây dựng bằng **Spring Boot 4.0.2 (Java 17)** theo kiến trúc **4 tầng phân tách nghiêm ngặt**:

```text
 Client Request (HTTP / REST)
       │
       ▼
 ┌────────────────────────────────────────────────────────────────────────┐
 │ 1. TẦNG BẢO MẬT (Security Filter Layer)                                │
 │    SecurityConfig.java & JwtAuthFilter.java                            │
 │    - Tắt CSRF, thiết lập Session Stateless.                           │
 │    - Đọc Header "Authorization: Bearer <token>", kiểm tra chữ ký JWT.  │
 │    - Nạp quyền (ROLE_USER, ROLE_STAFF, ROLE_ADMIN) vào SecurityContext.│
 └───────────────────┬────────────────────────────────────────────────────┘
                     │ Token hợp lệ
                     ▼
 ┌────────────────────────────────────────────────────────────────────────┐
 │ 2. TẦNG ĐIỀU PHỐI (Controller Layer)                                   │
 │    @RestController, @RequestMapping("/api/...")                        │
 │    - Nhận HTTP Request, RequestParam, RequestBody, Multipart File.     │
 │    - Lấy thông tin User hiện tại từ SecurityContextHolder.             │
 │    - Trả về ResponseEntity với mã trạng thái HTTP (200, 400, 403, 500).│
 └───────────────────┬────────────────────────────────────────────────────┘
                     │ Gọi xử lý nghiệp vụ
                     ▼
 ┌────────────────────────────────────────────────────────────────────────┐
 │ 3. TẦNG NGHIỆP VỤ (Service Layer)                                      │
 │    @Service: AuthServiceImpl, GeminiService, ProductHomeServiceImpl,...│
 │    - Kiểm tra điều kiện logic (mật khẩu khớp không, còn hàng không,...).│
 │    - Gọi API bên thứ 3 (Gemini 2.5 Flash, ZaloPay Sandbox Gateway).    │
 │    - Chuẩn bị dữ liệu DTO sạch trước khi trả về Controller.            │
 └───────────────────┬────────────────────────────────────────────────────┘
                     │ Gọi thao tác CSDL
                     ▼
 ┌────────────────────────────────────────────────────────────────────────┐
 │ 4. TẦNG DỮ LIỆU & GIAO DỊCH (Repository & Database Layer)              │
 │    @Repository: OrderRepositoryImpl, UserRepositoryImpl,...            │
 │    DatabaseDA.java (Quản lý kết nối JDBC nguyên bản)                   │
 │    - Mở Connection từ DriverManager.                                   │
 │    - Quản lý Transaction thủ công: setAutoCommit(false), commit,       │
 │      rollback, khóa bi quan FOR UPDATE.                                │
 │    - Thực thi câu lệnh SQL với PreparedStatement chống SQL Injection.  │
 └───────────────────┬────────────────────────────────────────────────────┘
                     │ TCP Port 3306
                     ▼
             [( MySQL Database: midorimart )]
```

---

## 2. Điểm cốt lõi: Tại sao dự án chọn Raw JDBC thay vì Spring Data JPA?

Hầu hết các đồ án sinh viên sử dụng Spring Data JPA (Hibernate). Tuy nhiên, Midori Mart chủ động sử dụng **Raw JDBC thuần** thông qua lớp [`DatabaseDA.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Database/DatabaseDA.java).

### Ưu điểm kỹ thuật khi dùng Raw JDBC:
1. **Kiểm soát tuyệt đối các câu lệnh SQL**:
   - JPA thường tự động sinh ra những câu truy vấn rất phức tạp (lỗi N+1 queries, full table scan khi join nhiều bảng).
   - Với Raw JDBC, mọi câu lệnh `SELECT`, `JOIN`, `UPDATE` đều do lập trình viên trực tiếp viết, tối ưu chính xác theo các chỉ mục (`INDEX`) của MySQL.
2. **Kiểm soát Giao dịch (Transaction) ở mức độ chi tiết nhất**:
   - Trong nghiệp vụ đặt hàng và trừ kho (`OrderRepositoryImpl.java`), việc sử dụng:
     ```java
     conn.setAutoCommit(false);
     // 1. SELECT quantity FROM products WHERE id = ? FOR UPDATE (Khóa bi quan)
     // 2. UPDATE products SET quantity = quantity - ? ...
     // 3. INSERT INTO orders ... (Lấy Generated Key orderId)
     // 4. Batch INSERT INTO orderdetails ...
     // 5. Batch DELETE FROM cart ...
     conn.commit();
     ```
     giúp đảm bảo tính toàn vẹn **ACID (Atomicity, Consistency, Isolation, Durability)**. Nếu có 2 khách hàng cùng đặt món hàng cuối cùng tại cùng một tích tắc, câu lệnh `FOR UPDATE` sẽ bắt giao dịch thứ 2 phải chờ giao dịch thứ nhất hoàn tất, triệt tiêu hoàn toàn lỗi bán âm kho (overselling).
3. **An toàn bảo mật (Chống SQL Injection)**:
   - Toàn bộ tham số đầu vào được gán qua `ps.setInt(...)`, `ps.setString(...)` của `PreparedStatement`. Driver JDBC sẽ tự động escape các ký tự nguy hiểm (`'`, `"`, `--`), ngăn chặn tuyệt đối tin tặc tấn công tiêm mã SQL độc hại.

---

## 3. Phân tích chi tiết Phân hệ Bảo mật (Spring Security 6)

### A. Cấu hình phân quyền tại [`SecurityConfig.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/security/SecurityConfig.java)

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // Tắt CSRF vì kiến trúc REST dùng Bearer Token, không dùng Cookie Session
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)) // Không lưu session phía server
            .authorizeHttpRequests(auth -> auth
                // 1. Các URL công khai (Public) không cần token:
                .requestMatchers("/api/auth/login", "/api/auth/register", "/api/auth/refresh", 
                                 "/api/admin/chat/**", "/ws-chat/**", "/upload/**").permitAll()
                // 2. Các URL yêu cầu quyền ADMIN hoặc STAFF:
                .requestMatchers("/api/admin/products/**").hasAnyRole("ADMIN", "STAFF")
                // 3. Các URL chỉ dành riêng cho ADMIN:
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // 4. Các URL dành riêng cho STAFF và ADMIN:
                .requestMatchers("/api/staff/**").hasAnyRole("STAFF", "ADMIN")
                // 5. Mọi request còn lại (đặt hàng, giỏ hàng, xem hồ sơ) bắt buộc phải có Token:
                .anyRequest().authenticated()
            );

        // Chèn JwtAuthFilter vào trước bộ lọc UsernamePasswordAuthenticationFilter mặc định
        http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
```

### B. Cơ chế bắt và kiểm tra Token tại [`JwtAuthFilter.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/security/JwtAuthFilter.java)

1. Mỗi request từ Android gửi tới server sẽ đi qua `doFilterInternal`.
2. Filter đọc chuỗi `Authorization` trong Header. Nếu bắt đầu bằng `"Bearer "`:
   - Cắt lấy phần mã Token (`token = authHeader.substring(7)`).
   - Xóa bỏ dấu ngoặc kép thừa (nếu Android lỡ gửi kèm).
   - Gọi `jwtUtils.getEmailFromToken(token)` để trích xuất email người dùng.
3. Nếu email hợp lệ và chưa có ai đăng nhập trong thread hiện tại:
   - Gọi `userDetailsService.loadUserByUsername(email)` lấy thông tin user cùng danh sách quyền hạn (`Authorities`).
   - Gọi `jwtUtils.validateToken(token)` kiểm tra chữ ký và hạn sử dụng.
   - Tạo đối tượng `UsernamePasswordAuthenticationToken` và nạp vào `SecurityContextHolder.getContext().setAuthentication(...)`.
4. Nếu Token sai hoặc hết hạn, bộ lọc ghi log ra console và cho request đi tiếp. Khi tới `SecurityFilterChain`, Spring Security sẽ tự động chặn lại và trả về HTTP `401 / 403`.

---

## 4. Xử lý ảnh tĩnh và tệp đính kèm với `PhotoConfig.java`

Tại file [`PhotoConfig.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Config/PhotoConfig.java):

```java
@Configuration
public class PhotoConfig implements WebMvcConfigurer {
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/upload/**")
                .addResourceLocations("file:upload/");
    }
}
```

- **Mục đích**: Khi Admin upload ảnh sản phẩm hoặc người dùng đổi avatar, file ảnh vật lý được lưu vào thư mục `Backend_Midori/upload/`.
- Cấu hình này ánh xạ URL `http://10.0.2.2:8081/upload/<ten-anh.jpg>` trực tiếp vào thư mục đĩa cứng `upload/`.
- Phía Android, thư viện **Glide** chỉ cần gọi đường dẫn trên là có thể hiển thị ảnh ngay lập tức mà không cần viết thêm API download ảnh chuyên biệt.
- File [`application.properties`](file:///d:/DACS%203/Backend_Midori/src/main/resources/application.properties) hỗ trợ dung lượng upload lớn:
  - `spring.servlet.multipart.max-file-size=10MB`: Giới hạn mỗi file tối đa 10 MB.
  - `spring.servlet.multipart.max-request-size=50MB`: Giới hạn toàn bộ request (chứa nhiều ảnh sản phẩm) tối đa 50 MB.
