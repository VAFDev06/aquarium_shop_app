# LUỒNG THỰC THI 07: QUẢN LÝ VÀ CHUYỂN ĐỔI TRẠNG THÁI ĐƠN HÀNG (STAFF DASHBOARD & ORDER STATE MACHINE)

> **Phạm vi phân tích:** Luồng xử lý đơn hàng phía Nhân viên phục vụ (Staff) và theo dõi phía Khách hàng:
> 1. **Bảng điều khiển nhân viên (Staff Dashboard Metrics):** Thống kê thời gian thực số lượng đơn `confirmed`, `preparing`, `delivering`, `completed`.
> 2. **Cơ chế Nhận đơn độc quyền (Claim Order with Concurrency Lock):** Tránh tình trạng 2 nhân viên cùng nhận giao 1 đơn hàng qua điều kiện SQL nguyên tử.
> 3. **Máy trạng thái đơn hàng (Order State Machine Validation):** Kiểm tra tính hợp lệ của luồng chuyển trạng thái (`pending` $\rightarrow$ `confirmed/preparing` $\rightarrow$ `delivering` $\rightarrow$ `delivered_to_reception/completed`).
> 4. **Tự động thanh toán COD khi giao phòng thành công (Auto-settle payment):** Khi trạng thái giao hàng chuyển sang `completed`, cột `status` tài chính tự động cập nhật sang `paid`.
> 5. **Bắn thông báo đẩy in-app (In-app Notification):** Tự động tạo bản ghi thông báo chuông cho khách mỗi khi đơn đổi trạng thái.
> 6. **Khách hàng theo dõi qua 3 Tab:** `OrderHistoryActivity` phân loại `Pending` (Tab 0), `Shipping` (Tab 1), `Completed` (Tab 2).
> **Mã nguồn khảo sát:**
> - Android Staff UI: [`StaffDashboardActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/staff/StaffDashboardActivity.kt), [`StaffOrderListActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/staff/StaffOrderListActivity.kt)
> - Android Customer UI: [`OrderHistoryActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/order/OrderHistoryActivity.kt), [`OrderListFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/Order/OrderListFragment.kt)
> - Backend Controller: [`StaffController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/StaffController.java), [`OrderController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/OrderController.java)
> - Backend Repository: [`OrderRepositoryImpl.java:320-370`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java#L320-L370)
> - Database Tables: `orders`, `orderdetails`, `users`, `hotels`, `address`, `notifications`.

---

## Phần A — Thao tác khởi đầu

### 1. Bảng các thao tác trong luồng Quản lý đơn hàng

| Tác nhân | Màn hình | Thao tác người dùng | Function đầu tiên | Mục đích |
|---|---|---|---|---|
| **Nhân viên (Staff)** | `StaffDashboardActivity` | Mở màn hình hoặc kéo refresh | `viewModel.loadMetrics()` | Tải số lượng đơn theo 4 giai đoạn |
| **Nhân viên (Staff)** | `StaffDashboardActivity` | Nhấn thẻ "New Orders" hoặc "All Orders" | `openOrderList("confirmed")` | Mở danh sách đơn hàng cần tiếp nhận |
| **Nhân viên (Staff)** | `StaffOrderListActivity` | Nhấn nút "Claim Order" trên đơn hàng | `viewModel.claimOrder(orderId)` | Nhận đơn hàng về cho bản thân xử lý |
| **Nhân viên (Staff)** | `StaffOrderListActivity` | Chọn trạng thái mới ("Delivering" / "Completed") | `viewModel.updateStatus(id, newStatus)` | Cập nhật tiến độ giao hàng đến phòng |
| **Khách hàng (User)** | `OrderHistoryActivity` | Chuyển Tab (Pending / Shipping / Completed) | `OrderListFragment.fetchOrders()` | Lọc danh sách đơn hàng cá nhân theo tiến độ |

### 2. Khai báo sự kiện thực tế trong Android

Tại [`StaffDashboardActivity.kt:74-94`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/staff/StaffDashboardActivity.kt#L74-L94):
```kotlin
// Bấm thẻ thống kê để mở danh sách đơn theo trạng thái tương ứng
binding.cardNewOrders.setOnClickListener { openOrderList("confirmed") }
binding.cardPreparingOrders.setOnClickListener { openOrderList("preparing") }
binding.cardDeliveringOrders.setOnClickListener { openOrderList("delivering") }
binding.cardCompletedOrders.setOnClickListener { openOrderList("completed") }

// Bấm nút "My Orders" để xem các đơn do chính mình phụ trách
binding.btnMyOrders.setOnClickListener { openOrderList("my_orders") }
```

---

## Phần B — Call Stack và thứ tự thực thi

### Bảng chuỗi lời gọi hàm từ Staff Dashboard đến Database

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1 (Metrics)** | `StaffDashboardActivity.kt:59` | `StaffDashboardActivity` | `viewModel.loadMetrics()` | `onResume()` | Kích hoạt tải chỉ số dashboard |
| **2 (Metrics)** | `StaffController.java:29` | `StaffController` | `getDashboardMetrics()` | HTTP GET `/api/staff/dashboard/metrics` | Lấy ID staff từ JWT, gọi Repository |
| **3 (Metrics)** | `OrderRepositoryImpl.java` | `OrderRepositoryImpl` | `getStaffDashboardMetrics(staffId)` | StaffController | Đếm số lượng đơn theo từng `deliveryStatus` |
| **4 (Claim)** | `StaffOrderListActivity.kt` | `StaffOrderListActivity` | Click "Claim Order" | Nhân viên bấm nút trên item | Gửi yêu cầu nhận đơn |
| **5 (Claim)** | `StaffController.java:69` | `StaffController` | `claimOrder(@PathVariable int id)` | HTTP POST `/api/staff/orders/{id}/claim` | Kiểm tra điều kiện và gán `staffId` |
| **6 (Claim)** | `OrderRepositoryImpl.java:322` | `OrderRepositoryImpl` | `claimOrder(orderId, staffId)` | StaffController | **SQL có khóa tranh chấp:** Gán `staff_id` và set `deliveryStatus = 'preparing'` |
| **7 (Status)** | `StaffController.java:96` | `StaffController` | `updateOrderStatus(id, body)` | HTTP PUT `/api/staff/orders/{id}/status` | Kiểm tra máy trạng thái `isValidTransition()` |
| **8 (Status)** | `OrderRepositoryImpl.java:335` | `OrderRepositoryImpl` | `updateOrderDeliveryStatus(...)` | StaffController | Update `deliveryStatus` và CASE WHEN `completed` THEN `paid` |
| **9 (Notif)** | `StaffController.java:144` | `NotificationRepositoryImpl`| `insertNotification(...)` | Khi update thành công | Bắn thông báo trạng thái đơn hàng đến cho khách |
| **10 (User)** | `OrderListFragment.kt:58` | `OrderListFragment` | `getMyOrders(tabStatus)` | Khách mở lịch sử | HTTP GET `/orders/my-orders?status=0/1/2` |

---

## Phần C — Giải thích Code chi tiết theo từng chức năng

---

### 1. Cơ chế Nhận đơn độc quyền (Claim Order with Concurrency Lock)

Khi một đơn hàng mới xuất hiện, có thể có nhiều nhân viên giao hàng cùng nhìn thấy trên màn hình điện thoại và cùng bấm "Nhận đơn". Nếu không xử lý chuẩn, 2 nhân viên sẽ cùng nhận 1 đơn.

Dự án xử lý bằng **Câu lệnh SQL UPDATE nguyên tử có điều kiện khóa logic**:

Tại [`OrderRepositoryImpl.java:322-332`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java#L322-L332):
```java
@Override
public boolean claimOrder(int orderId, int staffId) {
    String sql = "UPDATE orders SET staff_id = ?, deliveryStatus = 'preparing', updated_at = NOW() " +
                 "WHERE id = ? AND (LOWER(deliveryStatus) IN ('pending', 'confirmed', 'new') OR staff_id IS NULL)";
    try (Connection conn = DatabaseDA.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setInt(1, staffId);
        ps.setInt(2, orderId);
        return ps.executeUpdate() > 0;
    } catch (SQLException e) { 
        e.printStackTrace(); 
    }
    return false;
}
```

**Giải thích cơ chế bảo vệ tranh chấp (Race Condition Protection):**
1. Mệnh đề `WHERE id = ? AND (LOWER(deliveryStatus) IN ('pending', 'confirmed', 'new') OR staff_id IS NULL)` là chốt chặn quyết định.
2. Khi Nhân viên A bấm nhận đơn trước dù chỉ 1 phần nghìn giây, lệnh UPDATE chạy thành công, gán `staff_id = Staff_A` và đổi `deliveryStatus = 'preparing'`. Lúc này `ps.executeUpdate()` trả về `1` (thành công).
3. Ngay sau đó, lệnh của Nhân viên B chạy tới. Nhưng điều kiện `WHERE` không còn thỏa mãn nữa (vì `deliveryStatus` đã là `'preparing'` và `staff_id` không còn là NULL).
4. `ps.executeUpdate()` trả về `0` (không có dòng nào bị sửa đổi).
5. Hàm trả về `false`, Backend trả về HTTP 400 kèm thông báo: *"Unable to claim order (may already be claimed)"*. Nhân viên B không thể cướp đơn của Nhân viên A!

---

### 2. Máy trạng thái đơn hàng (Order State Machine Validation)

Nhân viên không thể tùy tiện đổi trạng thái bất hợp lệ (ví dụ: một đơn hàng vừa mới tạo `pending` không thể nhảy cóc thẳng sang `completed` mà chưa qua khâu chuẩn bị và giao hàng).

Hệ thống triển khai Finite State Machine chặt chẽ tại [`StaffController.java:164-184`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/StaffController.java#L164-L184):
```java
private boolean isValidTransition(String current, String next) {
    if (current == null || current.isBlank()) current = "pending";
    current = current.toLowerCase().trim();
    next = next.toLowerCase().trim();
    if (current.equals(next)) return true; // Cho phép giữ nguyên
    
    switch (current) {
        case "pending":
            return next.equals("confirmed") || next.equals("preparing");
        case "confirmed":
            return next.equals("preparing");
        case "preparing":
            return next.equals("delivering");
        case "delivering":
            return next.equals("delivered_to_reception") || next.equals("completed");
        case "delivered_to_reception":
            return next.equals("completed");
        case "completed":
        default:
            return false; // Trạng thái kết thúc: Tuyệt đối không cho phép đổi tiếp!
    }
}
```

```mermaid
stateDiagram-v2
    [*] --> pending: Khách đặt hàng
    pending --> confirmed: Nhân viên xác nhận
    pending --> preparing: Nhân viên nhận đơn (Claim)
    confirmed --> preparing: Chuẩn bị cá & đóng gói
    preparing --> delivering: Nhân viên mang lên phòng
    delivering --> delivered_to_reception: Gửi tại lễ tân khách sạn
    delivering --> completed: Giao tận tay khách tại phòng
    delivered_to_reception --> completed: Khách nhận từ lễ tân
    completed --> [*]: Đơn hoàn tất (Terminal State)
```

---

### 3. Tự động thanh toán COD khi giao phòng thành công

Tại [`OrderRepositoryImpl.java:335-350`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java#L335-L350):
```java
@Override
public boolean updateOrderDeliveryStatus(int orderId, int staffId, String newStatus) {
    // Chỉ nhân viên đã claim đơn này (staff_id = ?) mới có quyền cập nhật
    // Khi giao hàng hoàn tất ('completed'), tự động đổi trạng thái tiền sang 'paid'
    String sql = "UPDATE orders SET deliveryStatus = ?, " +
                 "status = CASE WHEN LOWER(?) = 'completed' THEN 'paid' ELSE status END, " +
                 "updated_at = NOW() WHERE id = ? AND (staff_id = ? OR staff_id IS NULL)";
    try (Connection conn = DatabaseDA.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, newStatus);
        ps.setString(2, newStatus);
        ps.setInt(3, orderId);
        ps.setInt(4, staffId);
        return ps.executeUpdate() > 0;
    } catch (SQLException e) { 
        e.printStackTrace(); 
    }
    return false;
}
```
- **Giá trị thực tiễn:** Nếu khách chọn thanh toán tiền mặt (COD), khi đơn được tạo, `status = 'pending'`. Khi nhân viên mang cá cảnh hoặc phụ kiện thủy sinh đến phòng khách sạn, khách trả tiền mặt. Nhân viên bấm chọn **"Completed"** trên app của mình. Câu lệnh `CASE WHEN LOWER(?) = 'completed' THEN 'paid' ELSE status END` sẽ **đồng thời** ghi nhận: hàng đã giao xong và tiền đã thu đủ vào quỹ cửa hàng.

---

### 4. Tự động bắn thông báo chuông đến tài khoản Khách hàng

Tại [`StaffController.java:125-150`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/StaffController.java#L125-L150):
```java
String notiTitle = null;
String notiMsg = null;
String s = newStatus.toLowerCase().trim();

if (s.equals("confirmed")) {
    notiTitle = "Order Confirmed";
    notiMsg = "Your order has been confirmed and is now being processed.";
} else if (s.equals("preparing")) {
    notiTitle = "Order in Preparation";
    notiMsg = "Your order is currently being prepared.";
} else if (s.equals("delivering")) {
    notiTitle = "Order on the Way";
    notiMsg = "Your order is on the way to your room.";
} else if (s.equals("completed") || s.equals("delivered_to_reception")) {
    notiTitle = "Order Completed";
    notiMsg = "Your order has been completed successfully.";
}

if (notiTitle != null && notiMsg != null) {
    notificationRepository.insertNotification(updated.getUserId(), notiTitle, notiMsg);
}
```
- Khách hàng không cần mở app liên tục; mỗi lần nhân viên bấm chuyển trạng thái, hệ thống tự động sinh 1 thông báo chuông vào bảng `notifications` liên kết với `userId` của khách.

---

### 5. Khách hàng theo dõi qua 3 Tab tại `OrderHistoryActivity`

Tại [`OrderHistoryActivity.kt:41-59`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/order/OrderHistoryActivity.kt#L41-L59) và [`OrderListFragment.kt:58`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/Order/OrderListFragment.kt#L58):
```kotlin
TabLayoutMediator(binding.tabLayoutOrders, binding.viewPagerOrders) { tab, position ->
    tab.text = when (position) {
        0 -> "Pending"    // Tab 0: Đơn hàng mới đặt, chờ xác nhận / chuẩn bị
        1 -> "Shipping"   // Tab 1: Đơn hàng đang trên đường mang lên phòng
        2 -> "Completed"  // Tab 2: Đơn hàng đã giao thành công hoặc đã hủy
        else -> ""
    }
}.attach()
```
- Khi mở từng tab, `OrderListFragment` gọi API `getMyOrders(tabStatus)`. Backend phân loại theo điều kiện:
  - Tab 0 (`status = 0`): `WHERE deliveryStatus IN ('pending', 'confirmed', 'preparing')`.
  - Tab 1 (`status = 1`): `WHERE deliveryStatus = 'delivering'`.
  - Tab 2 (`status = 2`): `WHERE deliveryStatus IN ('completed', 'cancelled')`.

---

## Phần D — Truy vết dữ liệu chuyển trạng thái đơn hàng

| Giai đoạn | Thao tác nhân viên / khách | Cột `deliveryStatus` | Cột `status` (Tài chính) | Cột `staff_id` | Thông báo gửi khách |
|---|---|---|---|---|---|
| **Khởi tạo** | Khách bấm Place Order (COD) | `'pending'` | `'pending'` | `NULL` | *"Order placed successfully 🛎️"* |
| **Nhận đơn** | Nhân viên A bấm Claim Order | `'preparing'` | `'pending'` | `ID của Staff A` | *"Order in Preparation"* |
| **Giao hàng**| Nhân viên A chọn Delivering | `'delivering'` | `'pending'` | `ID của Staff A` | *"Order on the Way"* |
| **Hoàn tất** | Nhân viên A chọn Completed | `'completed'` | **`'paid'` (Tự đổi)** | `ID của Staff A` | *"Order Completed"* |

---

## Phần E — Xử lý Database

### 1. Bảng dữ liệu và các câu lệnh SQL thực tế

| Thao tác | Bảng tác động | Câu lệnh SQL thực tế trong mã nguồn |
|---|---|---|
| **Lấy Metrics Staff** | `orders` | `SELECT COUNT(CASE WHEN deliveryStatus = 'confirmed' THEN 1 END) as newOrders, COUNT(CASE WHEN deliveryStatus = 'preparing' AND staff_id = ? THEN 1 END) as preparingOrders... FROM orders` |
| **Nhận đơn (Claim)** | `orders` | `UPDATE orders SET staff_id = ?, deliveryStatus = 'preparing', updated_at = NOW() WHERE id = ? AND (LOWER(deliveryStatus) IN ('pending', 'confirmed', 'new') OR staff_id IS NULL)` |
| **Cập nhật trạng thái**| `orders` | `UPDATE orders SET deliveryStatus = ?, status = CASE WHEN LOWER(?) = 'completed' THEN 'paid' ELSE status END, updated_at = NOW() WHERE id = ? AND (staff_id = ? OR staff_id IS NULL)` |
| **Xem chi tiết đơn** | `orders`, `address`, `hotels`, `users` | `SELECT o.*, h.name as hotelName, ad.room_number, CONCAT('Room ', ad.room_number, ' - ', h.name) as fullAddress FROM orders o LEFT JOIN address ad ON o.addressid = ad.id LEFT JOIN hotels h ON ad.hotel_id = h.id LEFT JOIN users u_staff ON o.staff_id = u_staff.id WHERE o.id = ?` |
| **Tạo thông báo** | `notifications` | `INSERT INTO notifications (userId, title, message, created_at) VALUES (?, ?, ?, NOW())` |

---

## Phần F — Luồng quay về giao diện

```mermaid
sequenceDiagram
    autonumber
    actor Staff as Nhân viên giao hàng
    participant UI as StaffOrderListActivity
    participant Controller as StaffController
    participant Repo as OrderRepositoryImpl
    participant DB as MySQL Database
    participant CustomerApp as App Khách hàng (OrderHistory)

    Staff->>UI: Bấm "Claim Order" trên đơn hàng #104
    UI->>Controller: HTTP POST /api/staff/orders/104/claim
    Controller->>Repo: claimOrder(104, staffId)
    Repo->>DB: UPDATE orders SET staff_id=?, deliveryStatus='preparing' WHERE id=104 AND staff_id IS NULL
    DB-->>Repo: 1 row affected (Thành công)
    Repo-->>Controller: true
    Controller->>DB: INSERT INTO notifications ("Order in Preparation")
    Controller-->>UI: HTTP 200 {success: true, message: "Order claimed"}
    UI->>UI: Nút chuyển sang "Delivering"

    Staff->>UI: Bấm chuyển trạng thái sang "Completed"
    UI->>Controller: HTTP PUT /api/staff/orders/104/status {status: "completed"}
    Controller->>Controller: isValidTransition("delivering", "completed") -> TRUE
    Controller->>Repo: updateOrderDeliveryStatus(104, staffId, "completed")
    Repo->>DB: UPDATE orders SET deliveryStatus='completed', status='paid'
    DB-->>Repo: 1 row affected
    Controller->>DB: INSERT INTO notifications ("Order Completed")
    Controller-->>UI: HTTP 200 {success: true}

    CustomerApp->>CustomerApp: Kéo refresh Tab 2 (Completed) -> Đơn hàng #104 xuất hiện với nhãn "Completed"!
```

---

## Phần G — Nhánh lỗi và trường hợp ngoại lệ

| Tình huống ngoại lệ | Điều kiện kích hoạt | Vị trí xử lý trong mã nguồn | Kết quả trả về |
|---|---|---|---|
| **Đơn đã bị người khác nhận** | `staff_id != NULL` hoặc trạng thái không còn là `pending/confirmed` | `StaffController.java:88` & `OrderRepositoryImpl.java:324` | HTTP 400: `"Unable to claim order (may already be claimed...)"` |
| **Chuyển trạng thái nhảy cóc** | Gọi từ `pending` lên `completed` | `StaffController.java:112` (`isValidTransition` = false) | HTTP 400: `"Invalid status transition from pending to completed"` |
| **Sửa trạng thái đơn đã xong** | Cố tình sửa đơn đã ở trạng thái `completed` | `StaffController.java:180` | `isValidTransition` trả về `false`, từ chối cập nhật |
| **Nhân viên lạ sửa đơn** | `staffId` gửi lên không trùng với `orders.staff_id` | `OrderRepositoryImpl.java:340` (`WHERE staff_id = ?`) | `ps.executeUpdate()` trả về `0`, HTTP 400: `"Unable to update order"` |

---

## Phần H — Tóm tắt cách tự lần code và câu hỏi phản biện

### 1. Vị trí đặt Breakpoint khi kiểm tra luồng Staff
1. **Điểm dừng 1 (Tranh chấp nhận đơn):** Đặt breakpoint tại [`OrderRepositoryImpl.java:328`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java#L328). Cho 2 tài khoản staff cùng bấm nhận đơn để xem 1 người nhận được `rows = 1` và người kia nhận được `rows = 0`.
2. **Điểm dừng 2 (Kiểm tra máy trạng thái):** Đặt breakpoint tại [`StaffController.java:112`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/StaffController.java#L112) để xem kết quả hàm `isValidTransition`.
3. **Điểm dừng 3 (Tự thu tiền COD):** Đặt breakpoint tại [`OrderRepositoryImpl.java:347`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/OrderRepositoryImpl.java#L347) khi chuyển trạng thái sang `completed`. Kiểm tra lại bảng `orders` xem cột `status` có tự đổi từ `pending` sang `paid` hay không.

### 2. Câu hỏi phản biện đồ án thường gặp
- **Hỏi:** *"Làm sao hệ thống ngăn chặn hai nhân viên giao hàng cùng nhận một đơn?"*
  - **Trả lời:** Hệ thống dùng câu lệnh `UPDATE orders SET staff_id = ?, deliveryStatus = 'preparing' WHERE id = ? AND (LOWER(deliveryStatus) IN ('pending', 'confirmed', 'new') OR staff_id IS NULL)`. Đây là thao tác nguyên tử ở tầng Database Engine (MySQL Row Locking). Nhân viên nào gửi request đến trước sẽ khóa hàng và cập nhật thành công. Request của nhân viên thứ hai đến sau sẽ không tìm thấy dòng nào thỏa mãn điều kiện `WHERE` (vì `staff_id` đã có giá trị), trả về 0 dòng cập nhật và báo lỗi ngay trên giao diện.
- **Hỏi:** *"Tại sao lại cần hàm kiểm tra `isValidTransition` ở Controller?"*
  - **Trả lời:** Đây là mẫu thiết kế Finite State Machine (Máy trạng thái hữu hạn). Nó đảm bảo tính toàn vẹn của quy trình nghiệp vụ thực tế ngoài đời: một đơn hàng bắt buộc phải trải qua các khâu từ Chuẩn bị hàng $\rightarrow$ Mang lên phòng $\rightarrow$ Giao tận tay khách. Nó ngăn chặn lỗi người dùng hoặc kẻ xấu dùng Postman gửi request nhảy cóc trạng thái để gian lận.
