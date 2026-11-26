# LUỒNG THỰC THI 05: ĐẶT HÀNG VÀ GIAO DỊCH GIAO HÀNG (CHECKOUT & TRANSACTION EXECUTION)

> **Phạm vi phân tích:** Luồng người dùng tiến hành Đặt hàng từ màn hình Thanh toán (Checkout): Chọn thông tin Khách sạn & Số phòng (Address), Lựa chọn phương thức thanh toán Tiền mặt khi nhận hàng (COD - Cash On Delivery), Giao dịch JDBC Transaction mức độ nghiêm ngặt có Khóa Bi Quan (Pessimistic Locking `SELECT ... FOR UPDATE`), Trừ tồn kho nguyên tử (Atomic Inventory Reduction), Lưu bản ghi `orders` và batch insert `orderdetails`, Dọn dẹp bản ghi đã mua trong `cart`, Sinh thông báo đẩy in-app `notifications`, và Chuyển hướng người dùng về Lịch sử đơn hàng tab "Chờ xử lý".
> **Mã nguồn khảo sát:**
> - Android UI: [`CheckoutActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt), [`AddressSelectionActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/AddressSelectionActivity.kt)
> - Android Network: [`RetrofitClient.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/network/RetrofitClient.kt)
> - Backend Controller: [`OrderController.java:97-153`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java#L97-L153)
> - Backend Repository: [`OrderRepositoryImpl.java:101-200`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java#L101-L200), [`NotificationRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/NotificationRepositoryImpl.java)
> - Database Tables: `orders`, `orderdetails`, `products`, `cart`, `addresses`, `notifications`.

---

## Phần A — Thao tác khởi đầu

### 1. Bối cảnh người dùng thao tác
1. **Màn hình hiện tại:** `CheckoutActivity` (được mở từ `CartActivity` mang theo danh sách món `SELECTED_ITEMS` và `TOTAL_AMOUNT`).
2. **Chọn địa chỉ phòng khách sạn:** Người dùng ấn vào thẻ `cardAddressSection`, mở `AddressSelectionActivity` qua `ActivityResultLauncher`, chọn 1 địa chỉ phòng -> nhận về `currentAddressId`.
3. **Chọn phương thức thanh toán:** Mặc định chọn RadioButton `rbCod` ("Cash On Delivery").
4. **Hành động chốt:** Người dùng bấm nút lớn `btnPlaceOrder` ("Place Order").
5. **Điều kiện để hàm được gọi:**
   - Đã chọn địa chỉ: `currentAddressId != -1`.
   - Danh sách món `selectedItems` không được rỗng.
   - Nút `btnPlaceOrder` bị vô hiệu hóa ngay sau khi bấm (`isEnabled = false`) để chống gửi trùng lặp request (Double-submit prevention).

### 2. Khai báo sự kiện thực tế trong Android

Tại [`CheckoutActivity.kt:78-92`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt#L78-L92):
```kotlin
// Chọn địa chỉ nhận phòng
binding.cardAddressSection.setOnClickListener {
    val intent = Intent(this, AddressSelectionActivity::class.java)
    addressSelectionLauncher.launch(intent)
}

// Bấm nút Đặt hàng
binding.btnPlaceOrder.setOnClickListener {
    performPlaceOrder()
}
```

---

## Phần B — Call Stack và thứ tự thực thi

### Bảng chuỗi lời gọi hàm từ Android sang Database và quay lại

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1** | `CheckoutActivity.kt:124` | `CheckoutActivity` | `performPlaceOrder()` | Click `btnPlaceOrder` | Kiểm tra `currentAddressId`, đóng gói `OrderRequest` |
| **2** | `CheckoutActivity.kt:248` | `CheckoutActivity` | `apiService.placeOrder(request)` | Nhánh COD | Gửi HTTP POST `/orders/create` kèm JWT Token |
| **3** | `OrderController.java:97` | `OrderController` | `createOrder(@RequestBody OrderRequest)` | Spring MVC Dispatcher | Xác thực JWT -> lấy `userId`, ủy quyền cho Repository |
| **4** | `OrderRepositoryImpl.java:102` | `OrderRepositoryImpl` | `placeOrder(userId, addressId, total, method, items)` | OrderController | Mở Transaction: `conn.setAutoCommit(false)` |
| **5** | `OrderRepositoryImpl.java:113` | `OrderRepositoryImpl` | `SELECT ... FOR UPDATE` | Trong Transaction | **Khóa bi quan** các dòng sản phẩm, xác minh số lượng tồn kho |
| **6** | `OrderRepositoryImpl.java:134` | `OrderRepositoryImpl` | `UPDATE products SET quantity = quantity - ?` | Trong Transaction | Trừ số lượng kho nguyên tử có điều kiện `quantity >= ?` |
| **7** | `OrderRepositoryImpl.java:150` | `OrderRepositoryImpl` | `INSERT INTO orders ...` | Trong Transaction | Tạo bản ghi đơn hàng chính, lấy `orderId` sinh tự động |
| **8** | `OrderRepositoryImpl.java:166` | `OrderRepositoryImpl` | `INSERT INTO orderdetails` (Batch) | Trong Transaction | Lưu từng mặt hàng và đơn giá đã chốt vào chi tiết |
| **9** | `OrderRepositoryImpl.java:169` | `OrderRepositoryImpl` | `DELETE FROM cart WHERE id = ?` (Batch) | Trong Transaction | Xóa các món đã mua khỏi giỏ hàng của user |
| **10**| `OrderRepositoryImpl.java:189` | `OrderRepositoryImpl` | `conn.commit()` | Trong Transaction | **Commit Transaction** ghi nhận toàn bộ dữ liệu vĩnh viễn |
| **11**| `OrderController.java:132` | `OrderController` | `notificationRepository.insertNotification` | Sau khi commit thành công | Bắn thông báo chuông đến tài khoản khách hàng |
| **12**| `CheckoutActivity.kt:253` | `CheckoutActivity` | Callback `response.isSuccessful` | Retrofit IO Dispatcher | Hiện Toast thành công, điều hướng `OrderHistoryActivity` tab 0 |

---

## Phần C — Giải thích Code chi tiết theo từng dòng lệnh

---

### 1. Phía Android: Chuẩn bị request và bảo vệ chống spam click

Tại [`CheckoutActivity.kt:124-153`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt#L124-L153):
```kotlin
private fun performPlaceOrder() {
    // 1. Kiểm tra đã chọn khách sạn và số phòng chưa
    if (currentAddressId == -1) {
        Toast.makeText(this, "Please select a hotel and room!", Toast.LENGTH_SHORT).show()
        return
    }

    // 2. Xác định phương thức thanh toán được tích chọn
    val paymentMethod = when {
        binding.rbVisa.isChecked -> "VISA"
        binding.rbZaloPay.isChecked -> "ZaloPay"
        else -> "COD"
    }

    // 3. Vô hiệu hóa nút ngay lập tức để người dùng không bấm liên tiếp 2 lần sinh 2 đơn trùng!
    binding.btnPlaceOrder.isEnabled = false

    lifecycleScope.launch {
        try {
            val finalTotal = totalAmount + shippingFee
            val request = com.example.dacs3.model.OrderRequest(
                addressId = currentAddressId,
                totalAmount = finalTotal,
                paymentMethod = paymentMethod,
                items = selectedItems
            )
            // ...
```
- `binding.btnPlaceOrder.isEnabled = false`: Ngăn ngừa triệt để lỗi người dùng nhấn nút 2 lần liên tiếp trong lúc mạng chậm (Double-tap anomaly).

---

### 2. Phía Backend: Controller tiếp nhận và xác thực người dùng

Tại [`OrderController.java:97-116`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java#L97-L116):
```java
@PostMapping("/create")
public ResponseEntity<?> createOrder(@RequestBody OrderRequest request) {
    try {
        // Lấy thông tin tài khoản đăng nhập từ token JWT đã được xác thực qua JwtFilter
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();
        int userId = userRepository.findByEmail(email).getId();

        // Ủy thác thực thi giao dịch ACID hoàn chỉnh cho tầng Repository
        boolean success = orderRepository.placeOrder(
                userId,
                request.getAddressId(),
                request.getTotalAmount(),
                request.getPaymentMethod(),
                request.getItems()
        );
        // ...
```

---

### 3. Phía Repository: Trọng tâm Giao dịch ACID và Khóa Bi Quan (Pessimistic Locking)

Toàn bộ logic bảo vệ tồn kho và ghi dữ liệu được gói gọn trong một Transaction duy nhất tại [`OrderRepositoryImpl.java:101-200`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java#L101-L200):

#### Bước 3.1: Vô hiệu hóa Auto-Commit để mở ranh giới Transaction
```java
conn = DatabaseDA.getConnection();
conn.setAutoCommit(false); // BẮT ĐẦU TRANSACTION! Mọi lệnh SQL sau đây chỉ là tạm thời
```

#### Bước 3.2: Khóa dòng dữ liệu (Pessimistic Lock) chống Race Condition
```java
String checkStockSql = "SELECT name, quantity FROM products WHERE id = ? FOR UPDATE";
try (PreparedStatement psStock = conn.prepareStatement(checkStockSql)) {
    for (CartItemRequest item : items) {
        if (item.getQuantity() < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        psStock.setInt(1, item.getProductId());
        try (ResultSet rsStock = psStock.executeQuery()) {
            if (!rsStock.next()) {
                throw new IllegalArgumentException("Product not found: " + item.getProductName());
            }
            int availableStock = rsStock.getInt("quantity");
            String prodName = rsStock.getString("name");
            if (item.getQuantity() > availableStock) {
                throw new IllegalStateException("Only " + availableStock + " items are available for " + prodName + ".");
            }
        }
    }
}
```
- `FOR UPDATE` là gì? Khi câu lệnh này chạy, MySQL InnoDB sẽ đặt một **Exclusive Lock (X-Lock)** lên hàng dữ liệu của sản phẩm đó. Bất kỳ transaction nào khác (của người dùng khác cũng đang bấm mua món này cùng một mili-giây) đều **phải xếp hàng chờ** cho đến khi transaction này xong. Không ai có thể đọc hoặc sửa tồn kho lúc này, loại bỏ 100% rủi ro bán âm kho (Overselling)!

#### Bước 3.3: Trừ tồn kho an toàn
```java
String sqlStockDecrease = "UPDATE products SET quantity = quantity - ? WHERE id = ? AND quantity >= ?";
try (PreparedStatement psStockDec = conn.prepareStatement(sqlStockDecrease)) {
    for (CartItemRequest item : items) {
        psStockDec.setInt(1, item.getQuantity());
        psStockDec.setInt(2, item.getProductId());
        psStockDec.setInt(3, item.getQuantity()); // Điều kiện phụ: quantity >= ?
        int rows = psStockDec.executeUpdate();
        if (rows <= 0) {
            throw new IllegalStateException("Insufficient stock for: " + item.getProductName());
        }
    }
}
```

#### Bước 3.4: Tạo bản ghi đơn hàng chính và lấy ID sinh tự động
```java
String orderStatus = ("ZaloPay".equalsIgnoreCase(paymentMethod) || "VISA".equalsIgnoreCase(paymentMethod)) ? "paid" : "pending";

String sqlOrder = "INSERT INTO orders (userId, addressid, total, status, deliveryStatus, created_at) VALUES (?, ?, ?, ?, ?, NOW())";
PreparedStatement psOrder = conn.prepareStatement(sqlOrder, Statement.RETURN_GENERATED_KEYS);
psOrder.setInt(1, userId);
psOrder.setInt(2, addressId);
psOrder.setDouble(3, totalAmount);
psOrder.setString(4, orderStatus);
psOrder.setString(5, "pending");
psOrder.executeUpdate();

ResultSet rs = psOrder.getGeneratedKeys();
int orderId = 0;
if (rs.next()) {
    orderId = rs.getInt(1); // Lấy ID vừa tạo (ví dụ ID = 104)
}
```

#### Bước 3.5: Batch Insert Chi tiết đơn hàng & Batch Delete Giỏ hàng
```java
String sqlDetail = "INSERT INTO orderdetails (orderId, productId, productQuantity, price, productName) VALUES (?, ?, ?, ?, ?)";
PreparedStatement psDetail = conn.prepareStatement(sqlDetail);

String sqlDeleteCart = "DELETE FROM cart WHERE id = ?";
PreparedStatement psDeleteCart = conn.prepareStatement(sqlDeleteCart);

for (CartItemRequest item : items) {
    // 1. Chi tiết đơn hàng chốt cứng tên và giá tại thời điểm mua
    psDetail.setInt(1, orderId);
    psDetail.setInt(2, item.getProductId());
    psDetail.setInt(3, item.getQuantity());
    psDetail.setDouble(4, item.getPrice());
    psDetail.setString(5, item.getProductName());
    psDetail.addBatch();

    // 2. Gom lệnh xóa món đã mua khỏi giỏ
    if (item.getCartId() > 0) {
        psDeleteCart.setInt(1, item.getCartId());
        psDeleteCart.addBatch();
    }
}

psDetail.executeBatch();
psDeleteCart.executeBatch();
```

#### Bước 3.6: Cam kết dữ liệu (Commit) hoặc Hoàn tác toàn bộ (Rollback)
```java
    conn.commit(); // TẤT CẢ THÀNH CÔNG: Dữ liệu được ghi vĩnh viễn vào ổ đĩa!
    return true;
} catch (Exception e) {
    if (conn != null) {
        try { 
            conn.rollback(); // CÓ BẤT KỲ LỖI NÀO: Hủy toàn bộ thay đổi!
        } catch (SQLException ex) {}
    }
    e.printStackTrace();
    if (e instanceof RuntimeException) {
        throw (RuntimeException) e;
    }
    throw new RuntimeException(e.getMessage());
}
```

---

## Phần D — Truy vết dữ liệu (Data Trace)

### Bảng biến đổi dữ liệu một đơn hàng thực tế

Giả sử người dùng đặt mua: **Cá Neon Hoàng Gia (SL: 2, Đơn giá: 15.000đ)** và **Thức ăn cá Tetra (SL: 1, Đơn giá: 65.000đ)**, Phí giao phòng: 30.000đ. Địa chỉ: Phòng 402 Khách sạn Mường Thanh (`addressId = 3`).

| Vị trí | Dữ liệu đầu vào | Thao tác xử lý | Dữ liệu đầu ra |
|---|---|---|---|
| **Android UI** | 2 món chọn từ giỏ, `shippingFee = 30000` | Tính `total = (2*15000 + 1*65000) + 30000 = 125000` | Object `OrderRequest` (JSON) |
| **HTTP Body** | `{"addressId": 3, "totalAmount": 125000.0, "paymentMethod": "COD", "items": [...]}` | Gửi qua Retrofit POST `/orders/create` | Backend nhận DTO `OrderRequest` |
| **Token context** | Header `Authorization: Bearer ...` | Giải mã email `khach@gmail.com` | `userId = 8` |
| **products DB** | ID 10 (tồn 15), ID 24 (tồn 5) | `SELECT ... FOR UPDATE` & Trừ tồn kho | Tồn mới: ID 10 còn 13; ID 24 còn 4 |
| **orders DB** | `userId=8, addressId=3, total=125000, status='pending', deliveryStatus='pending'` | `psOrder.executeUpdate()` | `orderId = 104` |
| **orderdetails DB**| Dòng 1: `(104, 10, 2, 15000, 'Cá Neon')`<br>Dòng 2: `(104, 24, 1, 65000, 'Tetra')` | Batch execute | 2 bản ghi chi tiết đơn hàng |
| **cart DB** | `cartId = 41`, `cartId = 42` | Batch delete | Xóa 2 dòng trong giỏ hàng |
| **notifications** | `userId = 8`, Tiêu đề `"Order placed successfully 🛎️"` | Insert thông báo | Khách nhận chuông thông báo mới |
| **Android Result**| Nhận HTTP 200 `"Order placed successfully!"` | Mở `OrderHistoryActivity` tab 0 | Đơn hàng 104 hiển thị ngay ở tab "Pending" |

---

## Phần E — Xử lý Database

### 1. Bảng thứ tự thao tác Database trong một Giao dịch (Transaction)

| Thứ tự | Bảng | Thao tác | Điều kiện thực hiện | Mục đích & Ý nghĩa |
|---|---|---|---|---|
| **1** | `products` | `SELECT ... FOR UPDATE` | `WHERE id = ?` | Đặt khóa độc quyền (Exclusive Lock), kiểm tra số lượng tồn |
| **2** | `products` | `UPDATE` | `SET quantity = quantity - ? WHERE id = ? AND quantity >= ?` | Trừ tồn kho nguyên tử |
| **3** | `orders` | `INSERT` | `VALUES (userId, addressId, total, status, deliveryStatus, NOW())` | Tạo đơn hàng cha, sinh khóa chính `orderId` |
| **4** | `orderdetails` | `INSERT` (Batch) | `VALUES (orderId, productId, quantity, price, productName)` | Lưu chi tiết từng món hàng (Snapshot giá tại thời điểm mua) |
| **5** | `cart` | `DELETE` (Batch) | `WHERE id = ?` | Dọn sạch các món đã mua khỏi giỏ hàng |
| **6** | `Database` | `COMMIT` | Toàn bộ các bước 1 -> 5 thành công | Ghi nhận thay đổi vĩnh viễn vào hệ thống lưu trữ |
| **7** | `notifications`| `INSERT` | `VALUES (userId, title, message, NOW())` | Lưu thông báo gửi đến app khách hàng |

### 2. Phân tích tính toàn vẹn ACID trong dự án

- **Atomicity (Tính nguyên tử):** Hoặc là toàn bộ đơn hàng được tạo (trừ kho, tạo đơn, tạo chi tiết, xóa giỏ) hoặc là **không có bất kỳ thay đổi nào xảy ra**. Nếu máy chủ bị cúp điện hay gặp lỗi ở Bước 4 (lưu chi tiết), khối lệnh `catch` sẽ lập tức gọi `conn.rollback()`. Tồn kho của sản phẩm không bao giờ bị trừ dở dang, giỏ hàng không bị mất!
- **Consistency (Tính nhất quán):** Ràng buộc khóa ngoại `orderdetails.orderId REFERENCES orders.id` được đảm bảo vì `orderId` được lấy chính xác từ `psOrder.getGeneratedKeys()` trước khi gán vào `orderdetails`.
- **Isolation (Tính cô lập):** Mệnh đề `FOR UPDATE` đặt mức cô lập chống đọc bẩn (Dirty Read) và chống xung đột ghi (Write Skew). Nếu 2 khách hàng cùng đặt con cá cuối cùng trong kho tại cùng 1 giây, khách hàng thứ hai sẽ phải đợi; khi khách 1 hoàn tất, khách 2 sẽ nhận ngay ngoại lệ `IllegalStateException("Insufficient stock")` và giao dịch của họ an toàn bị rollback.
- **Durability (Tính bền vững):** Lệnh `conn.commit()` ép MySQL flush nhật ký redo log xuống đĩa cứng, bảo đảm dữ liệu đơn hàng tồn tại vĩnh viễn kể cả khi ứng dụng restart ngay sau đó.

---

## Phần F — Luồng quay về giao diện Android

Tại [`CheckoutActivity.kt:247-270`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt#L247-L270):
```kotlin
val response = RetrofitClient.getInstance(this@CheckoutActivity).placeOrder(request)

if (response.isSuccessful) {
    Toast.makeText(this@CheckoutActivity, "Order placed successfully!", Toast.LENGTH_LONG).show()

    // Chuyển sang màn hình Lịch sử đơn hàng, trỏ đúng vào Tab 0 ("Chờ xác nhận/Pending")
    val intent = Intent(this@CheckoutActivity, OrderHistoryActivity::class.java).apply {
        putExtra("TARGET_TAB", 0)
    }
    startActivity(intent)
    finish() // Đóng CheckoutActivity để người dùng bấm nút Back không bị quay lại màn thanh toán!
} else {
    val errorMsg = response.errorBody()?.string() ?: "Server error while placing order!"
    Toast.makeText(this@CheckoutActivity, errorMsg, Toast.LENGTH_LONG).show()
    binding.btnPlaceOrder.isEnabled = true // Mở lại nút để người dùng thử lại
}
```

---

## Phần G — Sơ đồ luồng Đặt hàng (Sequence & Activity Diagrams)

### 1. Sequence Diagram luồng Đặt hàng thành công

```mermaid
sequenceDiagram
    autonumber
    actor User as Khách hàng
    participant UI as CheckoutActivity
    participant Controller as OrderController
    participant Repo as OrderRepositoryImpl
    participant DB as MySQL Database
    participant History as OrderHistoryActivity

    User->>UI: Nhấn "Place Order" (COD)
    UI->>UI: isEnabled = false (Khóa nút bấm)
    UI->>Controller: HTTP POST /orders/create (OrderRequest + JWT)
    Controller->>Repo: placeOrder(userId, addressId, total, method, items)
    Repo->>DB: conn.setAutoCommit(false) [MỞ TRANSACTION]
    Repo->>DB: SELECT quantity FROM products WHERE id=? FOR UPDATE [LOCK]
    DB-->>Repo: Còn hàng (Stock >= Qty)
    Repo->>DB: UPDATE products SET quantity = quantity - ?
    Repo->>DB: INSERT INTO orders -> Lấy generated orderId
    Repo->>DB: INSERT INTO orderdetails (Batch)
    Repo->>DB: DELETE FROM cart WHERE id=? (Batch)
    Repo->>DB: conn.commit() [COMMIT THÀNH CÔNG]
    Repo-->>Controller: true
    Controller->>DB: INSERT INTO notifications
    Controller-->>UI: HTTP 200 "Order placed successfully!"
    UI->>History: startActivity(OrderHistoryActivity, TAB 0)
    UI->>UI: finish()
```

### 2. Activity Diagram xử lý rủi ro và Rollback

```mermaid
flowchart TD
    Start([Bắt đầu đặt hàng]) --> CheckAddress{Đã chọn khách sạn & phòng?}
    CheckAddress -- Chưa --> ShowToastAddress[Báo lỗi: Chọn phòng khách sạn] --> End([Dừng])
    CheckAddress -- Rồi --> LockBtn[Disable nút Place Order]
    LockBtn --> SendAPI[Gửi POST /orders/create]
    SendAPI --> StartTx[Bắt đầu JDBC Transaction: setAutoCommit false]
    StartTx --> LockStock[SELECT products FOR UPDATE]
    LockStock --> CheckStock{Tồn kho còn đủ?}
    CheckStock -- Thiếu hàng --> ThrowError[Ném IllegalStateException]
    CheckStock -- Đủ hàng --> DecStock[UPDATE products: Trừ tồn kho]
    DecStock --> InsertOrder[INSERT INTO orders: Sinh orderId]
    InsertOrder --> InsertDetails[INSERT INTO orderdetails & DELETE cart]
    InsertDetails --> CommitTx{Có lỗi phát sinh?}
    CommitTx -- Có lỗi --> Rollback[conn.rollback() Hoàn tác 100%]
    Rollback --> ReturnErr[Trả HTTP 400 Bad Request]
    ReturnErr --> EnableBtn[Enable lại nút bấm trên UI] --> ShowToastErr[Hiện thông báo lỗi]
    CommitTx -- Không lỗi --> CommitOk[conn.commit() Thành công]
    CommitOk --> InsertNotif[Lưu thông báo chuông]
    InsertNotif --> Return200[Trả HTTP 200 OK]
    Return200 --> NavHistory[Mở OrderHistoryActivity Tab 0 & finish Checkout]
```

---

## Phần H — Tóm tắt cách tự lần code và câu hỏi phản biện

### 1. Vị trí đặt Breakpoint khi kiểm tra luồng Đặt hàng
1. **Điểm dừng 1 (Android gửi đơn):** Đặt breakpoint tại [`CheckoutActivity.kt:148`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt#L148) để xem `currentAddressId`, `paymentMethod`, và danh sách `selectedItems`.
2. **Điểm dừng 2 (Backend kiểm tra Transaction):** Đặt breakpoint tại [`OrderRepositoryImpl.java:106`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java#L106) (`conn.setAutoCommit(false)`). Bước từng dòng (F8) qua `FOR UPDATE`, `executeUpdate()`, và `getGeneratedKeys()`.
3. **Điểm dừng 3 (Kiểm tra Rollback):** Thử sửa database cho 1 sản phẩm có tồn kho bằng `0`, sau đó đặt hàng món đó. Quan sát luồng nhảy thẳng vào dòng `conn.rollback()` tại dòng 193.

### 2. Câu hỏi phản biện đồ án thường gặp
- **Hỏi:** *"Tại sao trong OrderRepositoryImpl lại dùng `SELECT ... FOR UPDATE` mà không chỉ dùng câu `SELECT` bình thường?"*
  - **Trả lời:** Nếu dùng `SELECT` thông thường, hai khách hàng cùng ấn mua sản phẩm cuối cùng tại một thời điểm đều đọc thấy tồn kho bằng 1. Cả hai cùng vượt qua điều kiện kiểm tra và cùng trừ kho, dẫn đến tồn kho bị âm (-1) và bán vượt quá số lượng hàng có thật (Race Condition). Câu lệnh `FOR UPDATE` kích hoạt Khóa Bi Quan (Pessimistic Lock) trong MySQL InnoDB, buộc transaction thứ hai phải chờ transaction thứ nhất hoàn tất mới được đọc, đảm bảo tính nhất quán tuyệt đối.
- **Hỏi:** *"Tại sao bảng orderdetails lại lưu cột price và productName trong khi bảng products đã có hai cột này?"*
  - **Trả lời:** Đây là thiết kế **Lưu trữ dữ liệu lịch sử (Historical Snapshot Pattern)**. Trong tương lai, người quản trị có thể tăng giá hoặc đổi tên sản phẩm trong bảng `products`. Nếu `orderdetails` chỉ lưu `productId` mà không lưu giá tại thời điểm mua, hóa đơn cũ của khách hàng và doanh thu đã báo cáo cho kế toán trong quá khứ sẽ bị sai lệch.
- **Hỏi:** *"Nếu quá trình lưu orderdetails bị lỗi thì đơn hàng cha orders và tồn kho sản phẩm sẽ ra sao?"*
  - **Trả lời:** Nhờ cơ chế `conn.setAutoCommit(false)` và `conn.rollback()` trong khối `catch`, toàn bộ các thao tác trước đó (trừ kho sản phẩm, tạo bản ghi orders) đều bị hủy bỏ hoàn toàn như chưa từng xảy ra. Cơ sở dữ liệu trở lại trạng thái nguyên vẹn ban đầu.
