# 08 — LUỒNG GIỎ HÀNG, ĐẶT HÀNG VÀ THANH TOÁN (CART, CHECKOUT & PAYMENT FLOW)

---

## 1. Tổng quan Nghiệp vụ

Đây là luồng nghiệp vụ xương sống của dự án Midori Mart, kết hợp chặt chẽ giữa 3 phân hệ:
1. **Giỏ hàng (`cart`)**: Khách hàng gom nhiều món đồ, thay đổi số lượng, chọn những món muốn mua.
2. **Chọn phòng nhận hàng (`hotels` & `address`)**: Đặc thù của siêu thị tiện ích khách sạn — khách chọn Khách sạn đang lưu trú, nhập số phòng, tên khách nhận và số điện thoại liên lạc.
3. **Thanh toán đa kênh (Multi-Payment Methods)**:
   - **COD (Thanh toán tiền mặt khi nhận tại phòng)**: Nhân viên mang đồ đến tận cửa phòng rồi mới thu tiền.
   - **ZaloPay Sandbox (Cổng thanh toán điện tử v2)**: Tạo mã thanh toán có chữ ký HMAC-SHA256, chuyển sang app ZaloPay hoặc web quét mã QR, tự động đối soát giao dịch khi khách quay lại app.
   - **Thẻ VISA Quốc tế (Giả lập cổng thanh toán thẻ tín dụng)**: Xác thực thẻ và tự động chuyển trạng thái đơn sang đã thanh toán (`paid`).
4. **Kiểm soát Giao dịch & Khóa Kho (Pessimistic Locking Transaction)**: Trừ tồn kho an toàn bằng `SELECT ... FOR UPDATE`, ghi nhận chi tiết hóa đơn và dọn dẹp giỏ hàng trong cùng 1 khối Transaction nguyên tử.

---

## 2. Sơ đồ tuần tự Đặt hàng & Thanh toán (Checkout Sequence Diagram)

```mermaid
sequenceDiagram
    autonumber
    actor Customer as Khách hàng
    participant CheckoutUI as CheckoutActivity
    participant Retrofit as RetrofitClient
    participant OrderCtrl as OrderController
    participant Repo as OrderRepositoryImpl
    participant ZaloGateway as Cổng ZaloPay Sandbox
    participant DB as MySQL Database

    Customer->>CheckoutUI: Bấm "Đặt hàng" (Chọn ZaloPay hoặc COD)
    alt Trường hợp 1: Chọn COD (Tiền mặt)
        CheckoutUI->>Retrofit: POST /api/order/create (OrderRequest)
        Retrofit->>OrderCtrl: createOrder(request)
        OrderCtrl->>Repo: placeOrder(userId, addressId, total, "COD", items)
        Repo->>DB: conn.setAutoCommit(false)
        Repo->>DB: SELECT quantity FROM products WHERE id=? FOR UPDATE
        alt Còn đủ hàng trong kho
            Repo->>DB: UPDATE products SET quantity = quantity - ?
            Repo->>DB: INSERT INTO orders (status='pending', deliveryStatus='pending')
            Repo->>DB: Batch INSERT INTO orderdetails
            Repo->>DB: Batch DELETE FROM cart WHERE id IN (...)
            Repo->>DB: conn.commit()
            OrderCtrl->>DB: INSERT INTO notifications (Báo đặt đơn COD thành công)
            OrderCtrl-->>CheckoutUI: 200 OK "Order placed successfully!"
            CheckoutUI->>Customer: Mở màn hình Lịch sử đơn hàng (Tab Chờ xác nhận)
        else Hết hàng hoặc số lượng không đủ
            Repo->>DB: conn.rollback()
            OrderCtrl-->>CheckoutUI: 400 Bad Request "Insufficient stock!"
            CheckoutUI->>Customer: Báo lỗi hết hàng, giữ nguyên giỏ
        end
    else Trường hợp 2: Chọn ZaloPay
        CheckoutUI->>Retrofit: POST /api/order/create-zalopay (OrderRequest)
        OrderCtrl->>OrderCtrl: Tính toán mã HMAC-SHA256 từ AppID, Key1, Amount
        OrderCtrl->>ZaloGateway: POST https://sb-openapi.zalopay.vn/v2/create
        ZaloGateway-->>OrderCtrl: Trả về order_url & app_trans_id
        OrderCtrl-->>CheckoutUI: 200 OK (order_url, app_trans_id)
        CheckoutUI->>CheckoutUI: Lưu pending_trans_id vào SharedPreferences
        CheckoutUI->>Customer: Mở trình duyệt Web / App ZaloPay để thanh toán
        Note over Customer, CheckoutUI: Khách thanh toán xong và quay lại App
        CheckoutUI->>CheckoutUI: onResume() phát hiện pending_trans_id
        CheckoutUI->>Retrofit: POST /api/order/check-zalopay?app_trans_id=...
        OrderCtrl->>ZaloGateway: POST https://sb-openapi.zalopay.vn/v2/query
        ZaloGateway-->>OrderCtrl: return_code = 1 (Giao dịch thành công)
        OrderCtrl->>Repo: placeOrder(..., paymentMethod="ZaloPay", status="paid")
        Repo->>DB: Trừ kho + Lưu đơn status='paid' + Xóa giỏ
        OrderCtrl->>DB: INSERT INTO notifications (Báo ZaloPay thành công 💸)
        OrderCtrl-->>CheckoutUI: 200 OK "Payment successful!"
        CheckoutUI->>Customer: Mở Lịch sử đơn hàng
    end
```

---

## 3. Lần vết từng đoạn code then chốt (Code Breakdown)

### A. Giao dịch nguyên tử trừ kho tại [`OrderRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java)

Đoạn code thể hiện trình độ Senior về quản lý dữ liệu:

```java
// 1. Tắt chế độ tự động commit để mở Transaction
conn = DatabaseDA.getConnection();
conn.setAutoCommit(false);

// 2. Khóa bi quan kiểm tra số lượng tồn kho của từng mặt hàng
String checkStockSql = "SELECT name, quantity FROM products WHERE id = ? FOR UPDATE";
try (PreparedStatement psStock = conn.prepareStatement(checkStockSql)) {
    for (CartItemRequest item : items) {
        psStock.setInt(1, item.getProductId());
        try (ResultSet rsStock = psStock.executeQuery()) {
            if (!rsStock.next()) throw new IllegalArgumentException("Không tìm thấy sản phẩm");
            int availableStock = rsStock.getInt("quantity");
            if (item.getQuantity() > availableStock) {
                // Ném exception để kích hoạt rollback ngay lập tức
                throw new IllegalStateException("Chỉ còn " + availableStock + " món cho " + rsStock.getString("name"));
            }
        }
    }
}

// 3. Trừ tồn kho đồng thời với điều kiện an toàn quantity >= ?
String sqlStockDecrease = "UPDATE products SET quantity = quantity - ? WHERE id = ? AND quantity >= ?";
try (PreparedStatement psStockDec = conn.prepareStatement(sqlStockDecrease)) {
    for (CartItemRequest item : items) {
        psStockDec.setInt(1, item.getQuantity());
        psStockDec.setInt(2, item.getProductId());
        psStockDec.setInt(3, item.getQuantity());
        int rows = psStockDec.executeUpdate();
        if (rows <= 0) throw new IllegalStateException("Số lượng tồn kho không đủ!");
    }
}

// 4. Lưu đơn hàng chính và lấy ID vừa sinh tự động
String sqlOrder = "INSERT INTO orders (userId, addressid, total, status, deliveryStatus, created_at) VALUES (?, ?, ?, ?, ?, NOW())";
PreparedStatement psOrder = conn.prepareStatement(sqlOrder, Statement.RETURN_GENERATED_KEYS);
// ... gán tham số ...
psOrder.executeUpdate();
ResultSet rs = psOrder.getGeneratedKeys();
int orderId = rs.next() ? rs.getInt(1) : 0;

// 5. Thêm chi tiết đơn hàng và dọn giỏ hàng theo Batch (gom nhiều lệnh chạy 1 lần)
for (CartItemRequest item : items) {
    psDetail.setInt(1, orderId);
    psDetail.setInt(2, item.getProductId());
    psDetail.setInt(3, item.getQuantity());
    psDetail.setDouble(4, item.getPrice());
    psDetail.setString(5, item.getProductName());
    psDetail.addBatch();

    if (item.getCartId() > 0) {
        psDeleteCart.setInt(1, item.getCartId());
        psDeleteCart.addBatch();
    }
}
psDetail.executeBatch();
psDeleteCart.executeBatch();

// 6. Chốt toàn bộ các thay đổi vào CSDL
conn.commit();
```

---

### B. Cơ chế tạo chữ ký ZaloPay HMAC-SHA256 tại [`OrderController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java)

Theo tài liệu tích hợp cổng thanh toán ZaloPay Sandbox:
- Chuỗi dữ liệu ký MAC gồm 7 trường phân tách bằng dấu gạch đứng `|`:
  `app_id|app_trans_id|app_user|amount|app_time|embed_data|item`
- Thuật toán băm: `HmacSHA256` với khóa bí mật cấu hình qua biến môi trường `ZALOPAY_KEY1`.
- Mã hash được tính tại [`HMACUtil.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Config/HMACUtil.java).
- Khi ZaloPay nhận request, họ sẽ tự tính lại mã MAC này với `KEY1`. Nếu 2 chuỗi băm khớp nhau 100%, ZaloPay xác nhận request xuất phát từ chính hệ thống Midori Mart và không bị kẻ gian sửa đổi số tiền trên đường truyền.

---

### C. Cơ chế kiểm tra giao dịch khi người dùng quay lại App (`onResume`)
Tại [`CheckoutActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/checkout/CheckoutActivity.kt):

- Khi người dùng bấm thanh toán ZaloPay, app mở trình duyệt web:
  ```kotlin
  val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(orderUrl))
  startActivity(browserIntent)
  ```
- App lưu `appTransId` vào `SharedPreferences`:
  ```kotlin
  val prefs = getSharedPreferences("ZaloPayPrefs", Context.MODE_PRIVATE)
  prefs.edit().putString("pending_trans_id", appTransId).apply()
  ```
- Khi người dùng hoàn tất thanh toán hoặc hủy bỏ, họ nhấn phím Back hoặc mở lại ứng dụng Midori Mart.
- Hàm vòng đời `onResume()` trong `CheckoutActivity` lập tức thức dậy:
  ```kotlin
  override fun onResume() {
      super.onResume()
      val prefs = getSharedPreferences("ZaloPayPrefs", Context.MODE_PRIVATE)
      val savedTransId = prefs.getString("pending_trans_id", null)
      if (savedTransId != null) {
          prefs.edit().clear().apply() // Xóa vé chờ tránh kiểm tra lặp lại
          checkPaymentStatus(savedTransId) // Gọi API Backend đối soát với ZaloPay
      }
  }
  ```
- Đây là giải pháp xử lý cực kỳ thông minh trong môi trường đồ án sinh viên, không đòi hỏi phải cấu hình IP tĩnh Public hay Webhook phức tạp mà vẫn đối soát trạng thái giao dịch một cách hoàn hảo!
