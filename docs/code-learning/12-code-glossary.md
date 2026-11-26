# 12 — TỪ ĐIỂN THUẬT NGỮ VÀ ANNOTATION TRONG DỰ ÁN (CODE GLOSSARY)

---

## 1. Thuật ngữ & Annotation trong Java / Spring Boot

| Thuật ngữ / Annotation | Nơi xuất hiện trong dự án | Ý nghĩa và tác dụng thực tế |
|---|---|---|
| `@SpringBootApplication` | `Bedacs3Application.java` | Đánh dấu class khởi động chính của dự án Spring Boot, tự động kích hoạt tính năng quét Bean (`@ComponentScan`) và tự động cấu hình (`@EnableAutoConfiguration`). |
| `@Configuration` | `SecurityConfig.java`, `PhotoConfig.java`, `WebSocketConfig.java` | Đánh dấu lớp chứa các hàm khai báo cấu hình hệ thống và khởi tạo Bean. |
| `@Bean` | `SecurityConfig.java` | Đặt trên một phương thức để giao quyền cho Spring Container quản lý vòng đời đối tượng trả về (ví dụ: `BCryptPasswordEncoder`, `SecurityFilterChain`). |
| `@RestController` | 22 file Controller trong `BEMidori/controller/` | Kết hợp giữa `@Controller` và `@ResponseBody`. Báo cho Spring Boot biết class này sẽ tiếp nhận HTTP Request và tự động serialize kết quả trả về thành dữ liệu **JSON**. |
| `@RequestMapping` | Ở đầu các Controller | Định nghĩa tiền tố đường dẫn chung cho toàn bộ endpoint trong file (ví dụ: `@RequestMapping("/api/order")`). |
| `@CrossOrigin("*")` | Các Controller | Cho phép các máy khách từ tên miền hoặc cổng khác gọi API (tránh lỗi bảo mật CORS). |
| `@Autowired` | Khắp các Controller, Service | Kỹ thuật **Dependency Injection (Tiêm phụ thuộc)**. Spring Boot tự động tìm kiếm Bean tương ứng trong vùng chứa (Container) và gán vào biến, lập trình viên không phải tự gõ `new`. |
| `@Service` | Các file trong `BEMidori/Service/impl/` | Đánh dấu một lớp thuộc tầng Nghiệp vụ (Business Logic). |
| `@Repository` | Các file trong `BEMidori/Repository/impl/` | Đánh dấu một lớp thuộc tầng Thao tác CSDL (DAO/Repository). |
| `@RequestParam` | `OrderController.java`, `CartController.java` | Lấy giá trị từ chuỗi truy vấn URL (Query Parameter, ví dụ `?status=0`). |
| `@PathVariable` | `ProductApiController.java` | Lấy giá trị biến nằm trực tiếp trên đường dẫn URL (ví dụ `/products/{id}`). |
| `@RequestBody` | `AuthController.java`, `OrderController.java` | Tự động đọc khối nội dung JSON gửi lên trong HTTP Body và ánh xạ thành đối tượng Java DTO. |
| `@Component` | `JwtAuthFilter.java`, `JwtUtils.java` | Khai báo một lớp tiện ích chung do Spring quản lý Bean. |
| `OncePerRequestFilter` | `JwtAuthFilter.java` | Lớp cha của bộ lọc đảm bảo mỗi Request gửi đến server chỉ đi qua filter này đúng **1 lần duy nhất**, tránh việc lọc lặp lại gây chậm máy chủ. |
| `PreparedStatement` | Tất cả các file trong `Repository/impl/` | Đối tượng thực thi câu lệnh SQL có tham số dạng `?`, giúp tăng tốc độ biên dịch query và ngăn chặn triệt để tấn công **SQL Injection**. |
| `setAutoCommit(false)` | `OrderRepositoryImpl.java` | Tắt chế độ tự động lưu của JDBC để gom nhiều câu lệnh SQL vào chung một **Transaction (Giao dịch)**. |
| `conn.commit()` / `rollback()` | `OrderRepositoryImpl.java` | Chốt lưu toàn bộ dữ liệu khi thành công hoặc hoàn tác dữ liệu về trạng thái ban đầu nếu có bất kỳ lỗi nào phát sinh. |
| `Statement.RETURN_GENERATED_KEYS` | `OrderRepositoryImpl.java` | Yêu cầu MySQL trả về mã ID tự tăng vừa được tạo ra sau câu lệnh `INSERT INTO orders`. |
| `ps.addBatch()` & `executeBatch()` | `OrderRepositoryImpl.java` | Gom nhiều câu lệnh INSERT/DELETE lại để gửi sang MySQL xử lý 1 lần duy nhất, giảm thiểu độ trễ mạng TCP. |

---

## 2. Thuật ngữ & Khái niệm trong Android / Kotlin

| Thuật ngữ / Cú pháp | Nơi xuất hiện trong dự án | Ý nghĩa và tác dụng thực tế |
|---|---|---|
| `sealed class` | `UiState.kt` | Lớp niêm phong, định nghĩa danh sách hữu hạn các lớp con (`Idle`, `Loading`, `Success`, `Error`). Bắt buộc biểu thức `when` phải kiểm tra đủ các trường hợp. |
| `suspend fun` | `ApiService.kt`, `Repository/*.kt` | Hàm tạm ngưng trong Kotlin Coroutines. Cho phép thực hiện tác vụ nặng (như gọi mạng Retrofit) mà **không làm đơ/treo giao diện người dùng (Main Thread)**. |
| `viewModelScope` | Khắp các ViewModel | Phạm vi thực thi Coroutine gắn liền với vòng đời của ViewModel. Khi Activity/Fragment bị hủy, các tiến trình mạng đang chạy trong `viewModelScope` sẽ tự động bị hủy để tránh rò rỉ bộ nhớ. |
| `Dispatchers.IO` | `SplashActivity.kt`, `HomeViewModel.kt` | Luồng chạy chuyên biệt được tối ưu hóa cho các thao tác đọc/ghi tệp, gọi mạng internet và truy vấn cơ sở dữ liệu. |
| `Dispatchers.Main` | Các ViewModel và Coroutine | Luồng giao diện chính của Android (UI Thread). Chỉ có luồng này mới được phép cập nhật giao diện, đổi chữ, hiện dialog. |
| `LiveData` & `MutableLiveData` | Khắp các ViewModel | Lớp chứa dữ liệu có khả năng nhận biết vòng đời màn hình (`Lifecycle-aware`). Khi dữ liệu thay đổi, nó tự động thông báo tới các View đang quan sát (`observe`). |
| `ViewBinding` | Khắp các Activity/Fragment | Công nghệ an toàn kiểu thay thế hoàn toàn cho `findViewById`. Cho phép truy cập view trực tiếp qua đối tượng `binding.<id_view>`, tránh lỗi `NullPointerException`. |
| `BottomSheetDialogFragment` | `AIChatFragment.kt` | Cửa sổ hội thoại hiện lên từ đáy màn hình, người dùng có thể vuốt lên để mở rộng hoặc vuốt xuống để đóng lại. |
| `Interceptor` | `RetrofitClient.kt` | Người gác cổng ở tầng Network của OkHttp, can thiệp vào trước khi request được gửi đi (đính kèm Bearer Token) và sau khi nhận phản hồi (chặn mã 401 để refresh token). |
| `STOMP` | `SocketManager.kt` | Giao thức tin nhắn đơn giản chạy trên nền WebSocket, chia luồng theo cơ chế Đăng ký nhận tin (`Subscribe`) và Xuất bản tin (`Send`). |
| `CompositeDisposable` | `SocketManager.kt` | Túi chứa các luồng lắng nghe của thư viện RxJava. Giúp gom và hủy toàn bộ kết nối WebSocket cùng lúc chỉ bằng 1 dòng `dispose()`. |
| `SharedPreferences` | `TokenManager.kt` | Bộ nhớ lưu trữ dữ liệu dạng cặp `Key - Value` trên điện thoại Android, dùng để lưu trữ token và thông tin phiên người dùng lâu dài. |

---

## 3. Thuật ngữ CSDL & Tích hợp Bên ngoài

| Thuật ngữ | Ngữ cảnh sử dụng | Định nghĩa ngắn gọn dễ hiểu |
|---|---|---|
| **Pessimistic Locking (`FOR UPDATE`)** | Kiểm tra kho trong `OrderRepositoryImpl.java` | Khóa bi quan: Khóa chặt dòng dữ liệu sản phẩm trong CSDL ngay khi bắt đầu giao dịch, không cho bất kỳ ai khác sửa đổi dòng này cho đến khi giao dịch kết thúc. |
| **ACID** | Giao dịch đặt hàng | 4 thuộc tính vàng của CSDL: Tính nguyên tử (Atomicity), Tính nhất quán (Consistency), Tính cô lập (Isolation) và Tính bền vững (Durability). |
| **RAG (Retrieval-Augmented Generation)** | Trợ lý Gemini AI | Kỹ thuật truy xuất dữ liệu thực tế từ cơ sở dữ liệu nội bộ trước khi nạp vào câu lệnh mớm (Prompt) để mô hình AI trả lời chuẩn xác. |
| **Multimodal Vision** | Nhận diện sản phẩm bằng Camera | Khả năng của mô hình AI thế hệ mới tiếp nhận đầu vào đồng thời cả văn bản lẫn hình ảnh thị giác (Pixel/Base64). |
| **HMAC-SHA256** | Cổng thanh toán ZaloPay | Thuật toán sinh mã băm có sử dụng khóa bí mật (Secret Key), đảm bảo gói tin thanh toán không bị chỉnh sửa số tiền trên đường truyền. |
| **JWT (JSON Web Token)** | Xác thực người dùng | Chuỗi mã hóa gồm 3 phần (Header.Payload.Signature) dùng để chứng thực danh tính mà server không cần lưu session vào bộ nhớ RAM. |
