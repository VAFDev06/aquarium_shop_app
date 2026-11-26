# 02 — KIẾN TRÚC VÀ CÁC THÀNH PHẦN ANDROID (KOTLIN MVVM)

---

## 1. Mô hình kiến trúc MVVM trong dự án

Dự án Android Midori Mart áp dụng kiến trúc **MVVM (Model - View - ViewModel)** kết hợp **Repository Pattern**. Đây là kiến trúc tiêu chuẩn được Google khuyến nghị cho lập trình Android hiện đại:

```text
 ┌────────────────────────────────────────────────────────────────────────┐
 │                              VIEW LAYER                                │
 │  Activity / Fragment / BottomSheet / XML Layout (ViewBinding)          │
 └───────────────────┬────────────────────────────────▲───────────────────┘
                     │ User Interaction               │ Observes LiveData
                     ▼ (Click, Input, Scroll)         │ (UI updates)
 ┌────────────────────────────────────────────────────┴───────────────────┐
 │                           VIEWMODEL LAYER                              │
 │  Lưu giữ State UI, xử lý logic hiển thị, sống sót qua Configuration    │
 │  Change (xoay màn hình). Sử dụng viewModelScope / Coroutines.           │
 └───────────────────┬────────────────────────────────────────────────────┘
                     │ Calls suspend functions
                     ▼
 ┌────────────────────────────────────────────────────────────────────────┐
 │                          REPOSITORY LAYER                              │
 │  Trung gian dữ liệu: AIChatRepository, StaffRepository, AdminRepo,... │
 └───────────────────┬────────────────────────────────────────────────────┘
                     │ Calls Retrofit Interface
                     ▼
 ┌────────────────────────────────────────────────────────────────────────┐
 │                           NETWORK LAYER                                │
 │  RetrofitClient (OkHttp + TokenInterceptor + Silent Refresh)           │
 │  ApiService (RESTful HTTP Endpoints)                                   │
 └────────────────────────────────────────────────────────────────────────┘
```

### Tại sao lại chia như vậy?
- **Không nhồi nhét code vào Activity**: Ở các dự án sinh viên sơ khai, sinh viên thường gọi thẳng Retrofit hoặc viết logic kiểm tra dữ liệu ngay trong `MainActivity`. Khi màn hình phức tạp lên, file Activity lên tới vài nghìn dòng dẫn đến lỗi tràn bộ nhớ (`Memory Leak`), crash app khi xoay màn hình.
- **Tách biệt trách nhiệm (Separation of Concerns)**:
  - **View**: Chỉ có nhiệm vụ vẽ giao diện, lắng nghe sự kiện bấm nút và quan sát (`observe`) dữ liệu.
  - **ViewModel**: Không biết gì về View (không giữ biến `Context`, không giữ view widget), chỉ cung cấp dữ liệu qua `LiveData`.
  - **Repository**: Ẩn giấu chi tiết nguồn dữ liệu (dù sau này có đổi từ REST API sang Room Database cục bộ thì ViewModel vẫn không đổi).

---

## 2. Quản lý trạng thái giao diện với `UiState` & `LiveData`

Tại file [`d:\DACS 3\Midori\app\src\main\java\com\example\dacs3\util\UiState.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/util/UiState.kt):

```kotlin
sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<out T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}
```

### Giải thích kỹ thuật:
- **`sealed class` (Lớp niêm phong)**: Cho phép định nghĩa một tập hợp hữu hạn các trạng thái màn hình. Trình biên dịch Kotlin sẽ bắt buộc lập trình viên phải kiểm tra đủ các nhánh khi dùng lệnh `when (state)`, tránh bị quên trường hợp lỗi.
- **`<out T>` (Covariance Generic)**: Cho phép truyền bất kỳ kiểu dữ liệu nào (ví dụ `UiState<List<ProductHomeDTO>>` hay `UiState<Map<String, Any>>`).
- **4 trạng thái điển hình**:
  1. `Idle`: Trạng thái nghỉ ban đầu khi màn hình vừa mở, chưa có tác vụ nào chạy.
  2. `Loading`: Đang gọi API mạng, View dựa vào đây để hiện `ProgressBar` hoặc hiệu ứng Skeleton.
  3. `Success(val data: T)`: Gọi API thành công, đóng gói dữ liệu `data` để Adapter đổ lên `RecyclerView`.
  4. `Error(val message: String)`: Lỗi kết nối mạng, timeout hoặc server trả về lỗi. View sẽ ẩn loading và hiển thị `Toast` hoặc màn hình báo lỗi.

---

## 3. Quản lý Token & Cơ chế Tự động Refresh Token ngầm (Silent Refresh)

Cơ chế xác thực là điểm cốt lõi bảo vệ ứng dụng.

### A. Quản lý Token tại [`TokenManager.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/Token/TokenManager.kt)
Sử dụng `SharedPreferences` lưu trữ an toàn trên thiết bị:
- `KEY_ACCESS_TOKEN`: Mã vé ngắn hạn (15 phút).
- `KEY_REFRESH_TOKEN`: Mã vé dài hạn (7 ngày).
- `KEY_ROLE`: Vai trò người dùng (`ROLE_USER`, `ROLE_STAFF`, `ROLE_ADMIN`).
- `KEY_USER_NAME`: Tên hiển thị của tài khoản.
- `KEY_LANGUAGE`: Ngôn ngữ ứng dụng (`vi` hoặc `en`).

### B. Bộ lọc tự làm mới Token tại [`RetrofitClient.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/network/RetrofitClient.kt)
Khi một request bất kỳ đang chạy và máy chủ trả về mã HTTP `401 Unauthorized` hoặc `403 Forbidden` (do Access Token 15 phút vừa hết hạn):

```kotlin
val authInterceptor = Interceptor { chain ->
    var request = chain.request()
    val token = tokenManager.getAccessToken()
    if (token != null) {
        request = request.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
    }

    var response = chain.proceed(request)

    // Nếu server báo token hết hạn (401 hoặc 403)
    if (response.code == 401 || response.code == 403) {
        synchronized(lock) { // Khóa đồng bộ để tránh nhiều luồng cùng gọi refresh
            val refreshToken = tokenManager.getRefreshToken()
            if (refreshToken != null) {
                // Gọi API xin cấp vé mới chạy đồng bộ
                val newToken = refreshAccessTokenNgam(refreshToken)
                if (newToken != null) {
                    tokenManager.saveTokens(newToken, refreshToken)
                    val newRequest = chain.request().newBuilder()
                        .header("Authorization", "Bearer $newToken")
                        .build()
                    response.close() // Đóng response cũ bị lỗi
                    response = chain.proceed(newRequest) // Gửi lại request với token mới
                } else {
                    tokenManager.clearTokens() // Refresh token cũng chết -> Xóa dữ liệu
                }
            }
        }
    }
    response
}
```

> [!IMPORTANT]
> **Ý nghĩa thực tiễn**: Nhờ có `authInterceptor`, sinh viên khi viết các hàm gọi API ở màn hình giỏ hàng, đặt hàng hay đổi mật khẩu **hoàn toàn không cần lo lắng về việc token hết hạn**. Tất cả đều được tự động xử lý ngầm ở tầng Network!

---

## 4. Giao tiếp Thời gian thực (Realtime WebSocket STOMP)

Tại [`SocketManager.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/network/SocketManager.kt):

- Sử dụng thư viện `ua.naiksoftware.stomp:StompProtocolAndroid` chạy trên nền `OkHttp`.
- Đường dẫn kết nối: `ws://10.0.2.2:8081/ws-chat/websocket`.
- Giao thức **STOMP (Simple Text Oriented Messaging Protocol)**:
  - Khi kết nối, client gửi Frame `CONNECT` kèm Header `Authorization: Bearer <JWT>`.
  - Client đăng ký kênh nhận tin (Subscribe):
    - Khách hàng lắng nghe: `/topic/messages/{userId}`.
    - Admin lắng nghe: `/topic/admin/messages`.
  - Tự động kết nối lại khi rớt mạng (`scheduleReconnect`): Tính toán thời gian hoãn tăng dần (`exponential backoff`) tối đa 10 giây.
  - Quản lý bộ nhớ với RxJava `CompositeDisposable`: Hủy lắng nghe (`dispose`) ngay khi thoát màn hình chat để chống tràn RAM.

---

## 5. Đa ngôn ngữ (Localization) với `LocaleHelper`

Tại [`LocaleHelper.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/util/LocaleHelper.kt):
- Ứng dụng hỗ trợ cả tiếng Việt (`vi`) và tiếng Anh (`en`).
- Can thiệp vào hàm `attachBaseContext(newBase: Context)` ở cấp độ `App` (Application class) và từng `Activity`.
- Bằng cách ghi đè `Configuration.setLocale(Locale(lang))`, toàn bộ chuỗi văn bản trong `@string/...` được nạp lại theo ngôn ngữ người dùng đã chọn trong `ProfileFragment` mà không cần khởi động lại toàn bộ hệ điều hành điện thoại.

---

## 6. Sơ đồ điều hướng màn hình (Jetpack Navigation)

Tại [`nav_thuysinh.xml`](file:///d:/DACS%203/Midori/app/src/main/res/navigation/nav_thuysinh.xml):
- Đồ thị điều hướng điều khiển `HomeActivity` qua `FragmentContainerView`.
- Thanh điều hướng đáy `NafisBottomNav` chuyển đổi giữa 4 đỉnh chính:
  1. `nav_home` (`HomeFragment`)
  2. `nav_blog` (`BlogFragment`)
  3. `nav_notifications` (`NotificationFragment`)
  4. `nav_profile` (`ProfileFragment`)
- Sự kiện `addOnDestinationChangedListener` trong `HomeActivity.kt`: Khi người dùng chuyển vào `ProductDetailFragment`, thanh BottomNav tự động ẩn (`View.GONE`) để tối đa hóa không gian trải nghiệm sản phẩm, và tự động hiện lại khi bấm Back.
