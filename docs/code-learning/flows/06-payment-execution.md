# LUỒNG THỰC THI 06: TÍCH HỢP THANH TOÁN (COD, ZALOPAY SANDBOX VÀ VISA CARD SIMULATION)

> **Phạm vi phân tích:** Luồng chi tiết của 3 phương thức thanh toán trong ứng dụng:
> 1. **COD (Cash On Delivery):** Ghi nhận đơn tức thì, trạng thái `pending`, thanh toán tiền mặt khi nhân viên giao đến phòng.
> 2. **ZaloPay Sandbox Gateway (HMAC-SHA256):** Khởi tạo mã giao dịch `app_trans_id`, tạo chữ ký bảo mật 7 trường dữ liệu bằng thuật toán `HmacSHA256`, gọi API cổng Sandbox ZaloPay, điều hướng trình duyệt thanh toán, bắt sự kiện vòng đời `onResume` qua `SharedPreferences`, truy vấn kiểm tra kết quả giao dịch và chốt đơn hàng `paid`.
> 3. **VISA Card Simulation:** Ủy quyền cổng thẻ quốc tế giả lập, kiểm tra hạn mức và trạng thái ngân hàng phát hành, sinh mã `VISA_{timestamp}` và tạo đơn hàng `paid`.
> **Mã nguồn khảo sát:**
> - Android UI: [`CheckoutActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt) (dòng 137–270 và dòng 284–402)
> - Backend Controllers: [`OrderController.java:158-459`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java#L158-L459), [`PaymentController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/PaymentController.java)
> - Backend Config & Crypto: [`ZaloPayConfig.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Config/ZaloPayConfig.java), [`HMACUtil.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Config/HMACUtil.java)
> - Database Tables: `orders` (`status = 'paid'` hoặc `'pending'`), `orderdetails`, `products`, `cart`, `notifications`.

---

## Phần A — Thao tác khởi đầu

### 1. Bảng lựa chọn phương thức thanh toán

| Phương thức | Lựa chọn UI | Trạng thái ban đầu | Cổng xử lý ngoài? | Cơ chế chốt đơn |
|---|---|---|---|---|
| **COD** | RadioButton `rbCod` | `status = "pending"` | Không (Nội bộ) | Lưu đơn ngay lập tức qua transaction JDBC |
| **ZaloPay** | RadioButton `rbZaloPay` | Chưa lưu vào DB | Có (Cổng ZaloPay Sandbox) | Chuyển sang Web/App ZaloPay -> Quay lại app kiểm tra kết quả -> Chốt đơn `status = "paid"` |
| **VISA** | RadioButton `rbVisa` | Chưa lưu vào DB | Mô phỏng cổng thẻ | Ủy quyền thành công -> Gọi tiếp API chốt đơn `status = "paid"` |

### 2. Khai báo sự kiện tiếp nhận trên Android

Tại [`CheckoutActivity.kt:137-154`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt#L137-L154):
```kotlin
val paymentMethod = when {
    binding.rbVisa.isChecked -> "VISA"
    binding.rbZaloPay.isChecked -> "ZaloPay"
    else -> "COD"
}

val request = com.example.dacs3.model.OrderRequest(
    addressId = currentAddressId,
    totalAmount = finalTotal,
    paymentMethod = paymentMethod,
    items = selectedItems
)
```

---

## Phần B — Call Stack và thứ tự thực thi chuyên sâu ZALOPAY

### Bảng chuỗi lời gọi hàm của Cổng ZaloPay Sandbox

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1** | `CheckoutActivity.kt:164` | `CheckoutActivity` | `createZaloPayOrder(request)` | Nhấn nút Place Order khi chọn `ZaloPay` | Gửi HTTP POST `/orders/create-zalopay` |
| **2** | `OrderController.java:158` | `OrderController` | `createZaloPayOrder(@RequestBody request)` | Spring MVC Dispatcher | Sinh `app_trans_id`, đóng gói 10 tham số ZaloPay |
| **3** | `OrderController.java:243` | `HMACUtil` | `HMacHexStringEncode("HmacSHA256", KEY1, data)` | OrderController | Tạo chữ ký bảo mật số học MAC |
| **4** | `OrderController.java:296` | `RestTemplate` | `postForEntity(CREATE_ORDER_URL, entity)` | OrderController | Gọi cổng `https://sb-openapi.zalopay.vn/v2/create` |
| **5** | `CheckoutActivity.kt:175` | `CheckoutActivity` | `prefs.edit().putString("pending_trans_id", ...)` | Nhận `order_url` và `app_trans_id` | Lưu mã giao dịch tạm vào SharedPreferences |
| **6** | `CheckoutActivity.kt:180` | `CheckoutActivity` | `startActivity(Intent(ACTION_VIEW, Uri.parse(order_url)))` | CheckoutActivity | Mở trình duyệt Web sang trang thanh toán ZaloPay |
| **7** | *Trình duyệt Web* | *Cổng ZaloPay Sandbox* | Người dùng quét mã QR hoặc xác nhận demo | Người dùng thao tác ngoài ứng dụng | ZaloPay Sandbox ghi nhận thanh toán thành công |
| **8** | `CheckoutActivity.kt:284` | `CheckoutActivity` | `onResume()` | Android OS khi người dùng quay lại app | Đọc `pending_trans_id` từ `SharedPreferences` |
| **9** | `CheckoutActivity.kt:348` | `CheckoutActivity` | `checkZaloPayStatus(appTransId, request)` | `checkPaymentStatus()` trong `onResume` | Gửi HTTP POST `/orders/check-zalopay` |
| **10**| `OrderController.java:331` | `OrderController` | `checkZaloPayStatus(appTransId, request)` | Spring MVC Dispatcher | Ký MAC truy vấn `https://sb-openapi.zalopay.vn/v2/query` |
| **11**| `OrderController.java:408` | `OrderRepositoryImpl` | `placeOrder(..., "ZaloPay", ...)` | Nếu ZaloPay trả `return_code == 1` | Mở Transaction JDBC: Trừ kho, tạo đơn với `status="paid"` |
| **12**| `CheckoutActivity.kt:361` | `CheckoutActivity` | `startActivity(OrderHistoryActivity)` | Nhận HTTP 200 từ Backend | Chuyển sang màn hình đơn hàng đã thanh toán |

---

## Phần C — Giải thích Code chi tiết từng phương thức

---

### 1. Phương thức ZaloPay: Cơ chế Mã Hóa và Ký số HMAC-SHA256

#### Phía Backend: Cấu hình và công thức tạo chữ ký `mac`
Tại [`OrderController.java:170-252`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java#L170-L252):
```java
// 1. Sinh mã giao dịch duy nhất dạng yyMMdd_timestamp (quy chuẩn ZaloPay)
String app_trans_id = new java.text.SimpleDateFormat("yyMMdd").format(new java.util.Date())
        + "_" + System.currentTimeMillis();

// 2. Thiết lập 10 tham số theo đặc tả kỹ thuật ZaloPay v2
Map<String, Object> order = new HashMap<>();
order.put("app_id", ZaloPayConfig.APP_ID);        // ID ứng dụng do ZaloPay cấp (Sandbox: 2554)
order.put("app_trans_id", app_trans_id);          // Mã đơn duy nhất của Merchant
order.put("app_time", System.currentTimeMillis());// Thời gian tạo (mili-giây)
order.put("app_user", "User_" + userId);          // Tên tài khoản người mua
order.put("amount", (long) request.getTotalAmount()); // Số tiền thanh toán (VND nguyên thủy)
order.put("description", "Payment for order #" + app_trans_id);
order.put("bank_code", "");                       // Để trống để khách tự chọn nguồn tiền trên web
order.put("item", "[]");                          // JSON mảng sản phẩm
order.put("embed_data", "{}");                    // Dữ liệu mở rộng
order.put("callback_url", "https://www.google.com");

// 3. Quy tắc ghép chuỗi dữ liệu ký (Data String to Hash):
// data = app_id | app_trans_id | app_user | amount | app_time | embed_data | item
String data = order.get("app_id") + "|"
        + order.get("app_trans_id") + "|"
        + order.get("app_user") + "|"
        + order.get("amount") + "|"
        + order.get("app_time") + "|"
        + order.get("embed_data") + "|"
        + order.get("item");

// 4. Ký số bằng khóa bí mật KEY1 sử dụng thuật toán HMAC-SHA256
String mac = HMACUtil.HMacHexStringEncode("HmacSHA256", ZaloPayConfig.KEY1, data);
order.put("mac", mac); // Đính kèm chữ ký vào payload gửi đến ZaloPay
```
- **Ý nghĩa bảo mật:** Khóa bí mật `KEY1` chỉ được lưu trên máy chủ Backend của chúng ta và máy chủ ZaloPay. Khi nhận được chuỗi `data` cùng với `mac`, máy chủ ZaloPay sẽ dùng `KEY1` để băm lại `data`. Nếu kết quả băm trùng khớp với `mac`, ZaloPay mới chấp nhận cho mở cổng thanh toán. Kẻ xấu can thiệp sửa đổi số tiền trên đường truyền mạng sẽ lập tức làm sai lệch mã băm và bị từ chối ngay.

#### Phía Backend: Gửi yêu cầu mở cổng thanh toán
Tại [`OrderController.java:296-317`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java#L296-L317):
```java
ResponseEntity<String> response = restTemplate.postForEntity(
        ZaloPayConfig.CREATE_ORDER_URL, // "https://sb-openapi.zalopay.vn/v2/create"
        entity,
        String.class
);

ObjectMapper mapper = new ObjectMapper();
Map<String, Object> responseMap = mapper.readValue(response.getBody(), Map.class);
responseMap.put("app_trans_id", app_trans_id); // Gắn mã giao dịch để Android lưu trữ
return ResponseEntity.ok(responseMap);
```

#### Phía Android: Mở cổng và lưu trạng thái chờ vào SharedPreferences
Tại [`CheckoutActivity.kt:166-182`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt#L166-L182):
```kotlin
val jsonObject = JSONObject(responseString)
if (jsonObject.has("return_code") && jsonObject.getInt("return_code") == 1) {
    val orderUrl = jsonObject.getString("order_url")
    val appTransId = jsonObject.getString("app_trans_id")

    // Lưu mã giao dịch tạm thời vào bộ nhớ điện thoại
    val prefs = getSharedPreferences("ZaloPayPrefs", Context.MODE_PRIVATE)
    prefs.edit()
        .putString("pending_trans_id", appTransId)
        .putInt("saved_address_id", currentAddressId)
        .apply()

    // Bật Intent ACTION_VIEW đưa người dùng sang trình duyệt Web của ZaloPay
    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(orderUrl))
    startActivity(browserIntent)
}
```

---

### 2. Cơ chế Bắt sự kiện quay lại ứng dụng (`onResume` Hook)

Một trong những bài toán kinh điển của lập trình Android khi tích hợp Cổng thanh toán bên thứ ba (Web Checkout) là: **Làm thế nào để ứng dụng biết khách hàng đã thanh toán xong khi họ bấm nút Back quay lại App?**

Dự án giải quyết bằng kỹ thuật **Vòng đời `onResume` kết hợp SharedPreferences Persistence**:

Tại [`CheckoutActivity.kt:284-316`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt#L284-L316):
```kotlin
override fun onResume() {
    super.onResume()

    val prefs = getSharedPreferences("ZaloPayPrefs", Context.MODE_PRIVATE)
    val savedTransId = prefs.getString("pending_trans_id", null)

    // Nếu phát hiện có mã giao dịch đang chờ xử lý từ trước khi chuyển sang trình duyệt:
    if (savedTransId != null) {
        val savedAddressId = prefs.getInt("saved_address_id", -1)
        if (currentAddressId == -1) {
            currentAddressId = savedAddressId
        }

        // Xóa ngay mã chờ để tránh việc hàm checkPaymentStatus bị gọi lặp lại nếu onResume chạy lại
        prefs.edit().clear().apply()

        // Kích hoạt hàm kiểm tra kết quả giao dịch thực tế trên cổng
        checkPaymentStatus(savedTransId)
    }
}
```

#### Phía Backend: Truy vấn xác thực trạng thái từ máy chủ ZaloPay
Tại [`OrderController.java:331-415`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java#L331-L415):
```java
// Tạo chữ ký truy vấn: data = app_id | app_trans_id | key1
String data = appId + "|" + appTransId + "|" + key1;
String mac = HMACUtil.HMacHexStringEncode("HmacSHA256", key1, data);

// Gọi API Query chính thức của ZaloPay
ResponseEntity<String> response = restTemplate.postForEntity(
        "https://sb-openapi.zalopay.vn/v2/query",
        entity,
        String.class
);

JsonNode jsonResult = mapper.readTree(response.getBody());
int returnCode = jsonResult.get("return_code").asInt();

// return_code == 1 có nghĩa là ZaloPay xác nhận: KHÁCH ĐÃ THANH TOÁN TIỀN THẬT THÀNH CÔNG!
if (returnCode == 1) {
    // Lúc này Backend mới tiến hành trừ kho và lưu đơn hàng vào Database với trạng thái "paid"
    boolean success = orderRepository.placeOrder(
            userId,
            request.getAddressId(),
            request.getTotalAmount(),
            "ZaloPay",
            request.getItems()
    );
    // ...
```
- **Nguyên tắc bảo vệ chống gian lận (Anti-fraud principle):** Ứng dụng **không bao giờ tin tưởng client Android** tự xưng là "tôi đã thanh toán xong". Máy chủ Backend của chúng ta chủ động gửi request bí mật sang máy chủ ZaloPay qua URL `https://sb-openapi.zalopay.vn/v2/query` để đối soát. Chỉ khi máy chủ ZaloPay trả về `return_code == 1`, đơn hàng mới được tạo và trừ tồn kho!

---

### 3. Phương thức VISA Card Gateway Simulation

Tại [`PaymentController.java:19-50`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/PaymentController.java#L19-L50) và [`CheckoutActivity.kt:201-245`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt#L201-L245):
```java
@PostMapping("/visa")
public ResponseEntity<?> processVisaPayment(@RequestBody Map<String, Object> request) {
    double amount = ((Number) request.get("amount")).doubleValue();
    if (amount <= 0) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid payment amount."));
    }

    // Hỗ trợ kiểm thử kịch bản thẻ bị ngân hàng từ chối (Simulate decline)
    if (request.containsKey("simulateFail") && Boolean.TRUE.equals(request.get("simulateFail"))) {
        return ResponseEntity.ok(Map.of("success", false, "message", "Payment declined by issuing bank."));
    }

    // Cấp mã giao dịch ủy quyền thành công
    String transactionId = "VISA_" + System.currentTimeMillis();
    return ResponseEntity.ok(Map.of(
            "success", true,
            "transactionId", transactionId,
            "paymentMethod", "VISA",
            "amount", amount,
            "message", "Visa payment authorized successfully."
    ));
}
```
- Khi Android nhận được phản hồi `visaResponse.body()?.get("success") == true`, ứng dụng gọi tiếp `apiService.placeOrder(request)`. Backend ghi nhận đơn hàng với phương thức `"VISA"` và thiết lập cột `status = "paid"` (dòng 147 `OrderRepositoryImpl.java`).

---

## Phần D — Truy vết dữ liệu các phương thức thanh toán

| Vị trí | COD (Tiền mặt) | ZaloPay Sandbox | VISA Card |
|---|---|---|---|
| **Cơ chế khởi tạo** | Gọi trực tiếp `POST /orders/create` | Gọi `POST /orders/create-zalopay` | Gọi `POST /api/payment/visa` |
| **Dữ liệu ký mã hóa** | Không cần | 7 trường nối dấu `|` ký `HmacSHA256` | Payload JSON `{amount, currency}` |
| **Mã giao dịch** | Sinh tự động theo `orders.id` | Format `yyMMdd_timestamp` | Format `VISA_timestamp` |
| **Cổng tiếp nhận** | Spring Boot nội bộ | `https://sb-openapi.zalopay.vn/v2/create` | Controller mô phỏng nội bộ |
| **Giá trị cột `orders.status`**| `'pending'` (Chờ nhận tiền) | `'paid'` (Đã trừ tiền qua ZaloPay) | `'paid'` (Đã trừ thẻ tín dụng) |
| **Giá trị `deliveryStatus`** | `'pending'` | `'pending'` | `'pending'` |
| **Thông báo in-app** | `"Your COD order worth X VND has been received"` | `"Your order worth X VND has been successfully paid 💸"` | `"Your VISA order worth X VND has been paid successfully"` |

---

## Phần E — Xử lý Database & Ràng buộc thanh toán

### 1. Trạng thái trong bảng `orders`
Trong file [`OrderRepositoryImpl.java:147-156`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java#L147-L156):
```java
String orderStatus = ("ZaloPay".equalsIgnoreCase(paymentMethod) || "VISA".equalsIgnoreCase(paymentMethod)) 
        ? "paid" 
        : "pending";

String sqlOrder = "INSERT INTO orders (userId, addressid, total, status, deliveryStatus, created_at) " +
                  "VALUES (?, ?, ?, ?, ?, NOW())";
```
- **Ý nghĩa nghiệp vụ:**
  - Cột `status`: Đại diện cho **Trạng thái tài chính** (`paid`: tiền đã vào tài khoản cửa hàng; `pending`: chưa thu tiền).
  - Cột `deliveryStatus`: Đại diện cho **Trạng thái vận chuyển** (`pending`: đang chờ nhân viên nhận đơn; `processing`: đang mang đến phòng; `delivered`: đã giao tận tay khách; `cancelled`: đã hủy).
  - Khách thanh toán ZaloPay hoặc VISA: `status = 'paid'`, `deliveryStatus = 'pending'`. Nhân viên giao hàng chỉ việc mang sản phẩm đến phòng và không cần thu tiền.
  - Khách chọn COD: `status = 'pending'`, `deliveryStatus = 'pending'`. Khi nhân viên mang đến phòng, nhân viên sẽ thu tiền mặt rồi cập nhật cả hai trạng thái sang hoàn tất.

---

## Phần F — Sơ đồ luồng Tích hợp Thanh toán ZALOPAY

```mermaid
sequenceDiagram
    autonumber
    actor Customer as Khách hàng
    participant App as CheckoutActivity (App)
    participant Prefs as SharedPreferences
    participant Backend as OrderController
    participant ZaloGateway as Cổng ZaloPay Sandbox
    participant DB as MySQL Database

    Customer->>App: Chọn ZaloPay & Bấm Place Order
    App->>Backend: POST /orders/create-zalopay (OrderRequest)
    Backend->>Backend: Tạo app_trans_id & Ký HMAC-SHA256 (KEY1)
    Backend->>ZaloGateway: POST /v2/create (Payload + MAC)
    ZaloGateway-->>Backend: HTTP 200 {return_code: 1, order_url: "https://..."}
    Backend-->>App: Trả về order_url & app_trans_id
    App->>Prefs: Lưu pending_trans_id = app_trans_id
    App->>Customer: Mở Trình duyệt Web trang thanh toán ZaloPay
    Customer->>ZaloGateway: Xác nhận thanh toán Sandbox trên Web
    Customer->>App: Bấm phím Home / Back quay lại ứng dụng
    App->>App: onResume() phát hiện pending_trans_id trong Prefs!
    App->>Prefs: Xóa pending_trans_id (ngừa lặp)
    App->>Backend: POST /orders/check-zalopay (app_trans_id + OrderRequest)
    Backend->>Backend: Ký MAC truy vấn (appId + appTransId + key1)
    Backend->>ZaloGateway: POST /v2/query (Đối soát giao dịch)
    ZaloGateway-->>Backend: return_code: 1 (Xác nhận ĐÃ THANH TOÁN THẬT)
    Backend->>DB: Giao dịch JDBC: Trừ kho & Tạo đơn status='paid'
    DB-->>Backend: Commit thành công
    Backend-->>App: HTTP 200 "Payment successful!"
    App->>Customer: Chuyển sang OrderHistoryActivity (Đơn hàng đã thanh toán)
```

---

## Phần G — Nhánh lỗi và trường hợp ngoại lệ

| Tình huống ngoại lệ | Điều kiện kích hoạt | Vị trí xử lý trong mã nguồn | Hành vi hệ thống |
|---|---|---|---|
| **Khách hủy thanh toán ZaloPay** | Người dùng tắt trình duyệt Web không thanh toán | `OrderController.java:441` (`return_code != 1`) | Trả về `"ZaloPay: [Lý do hủy]"`. Không trừ kho, không tạo đơn hàng |
| **Sai chữ ký bảo mật MAC** | Dữ liệu bị giả mạo hoặc cấu hình sai KEY1 | Cổng ZaloPay Sandbox từ chối | ZaloPay trả về `return_code = 2`, báo lỗi `"Mac không hợp lệ"` |
| **Số tiền thanh toán $\le 0$** | Gửi amount âm hoặc bằng 0 | `PaymentController.java:27` | Trả HTTP 400: `"Invalid payment amount."` |
| **Mất kết nối khi quay lại app**| Mất mạng lúc hàm `onResume` gọi `checkPaymentStatus` | `CheckoutActivity.kt:390-399` | Báo Toast lỗi mạng, mở lại nút `Place Order` để khách thử lại |
| **Thẻ VISA bị từ chối** | Cờ mô phỏng `simulateFail = true` | `PaymentController.java:35-40` | Báo lỗi `"Payment declined by issuing bank."`, không tạo đơn |

---

## Phần H — Tóm tắt cách tự lần code và câu hỏi phản biện

### 1. Vị trí đặt Breakpoint khi kiểm tra Cổng thanh toán
1. **Điểm dừng 1 (Tạo chữ ký ZaloPay):** Đặt breakpoint tại [`OrderController.java:244`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java#L244). Quan sát chuỗi `data` ghép 7 trường và giá trị chuỗi băm hex `mac`.
2. **Điểm dừng 2 (Khôi phục trạng thái App):** Đặt breakpoint tại [`CheckoutActivity.kt:288`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt#L288) trong hàm `onResume()`. Mở trình duyệt Web rồi ấn phím quay lại để xem breakpoint nhảy vào dòng này.
3. **Điểm dừng 3 (Đối soát trạng thái ZaloPay):** Đặt breakpoint tại [`OrderController.java:393`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java#L393). Quan sát biến `returnCode` nhận về từ `https://sb-openapi.zalopay.vn/v2/query`.

### 2. Câu hỏi phản biện đồ án thường gặp
- **Hỏi:** *"Tại sao hệ thống không lưu đơn hàng vào Database trước khi đưa khách sang ZaloPay?"*
  - **Trả lời:** Nếu tạo đơn hàng và trừ kho trước khi khách thanh toán, nếu khách hủy giao dịch hoặc tắt trình duyệt, hệ thống sẽ bị tình trạng giữ chỗ kho ảo (Phantom Stock Hold) và phát sinh hàng loạt đơn hàng rác chưa thanh toán. Thiết kế của dự án chỉ lưu mã giao dịch tạm trên Client/Redis, khi nào Cổng thanh toán ZaloPay xác nhận tiền đã trừ thành công (`return_code == 1`), Backend mới thực hiện giao dịch trừ kho và lưu đơn hàng, đảm bảo tính nhất quán 100%.
- **Hỏi:** *"Chữ ký HMAC-SHA256 bảo vệ hệ thống trước những nguy cơ tấn công nào?"*
  - **Trả lời:** Nó bảo vệ chống lại tấn công Thay đổi dữ liệu trên đường truyền (Man-in-the-middle) và Tấn công giả mạo yêu cầu (Tampering). Nếu hacker bắt gói tin HTTP và đổi số tiền từ `1.000.000đ` thành `1.000đ`, máy chủ ZaloPay kiểm tra mã MAC với `KEY1` sẽ phát hiện chữ ký không khớp và từ chối giao dịch ngay lập tức.
