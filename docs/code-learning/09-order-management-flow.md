# 09 — LUỒNG QUẢN LÝ VÀ ĐIỀU PHỐI ĐƠN HÀNG (ORDER MANAGEMENT & DELIVERY FLOW)

---

## 1. Vòng đời Trạng thái Đơn hàng (Order State Machine)

Một đơn hàng trong Midori Mart trải qua 6 trạng thái giao hàng chính (`deliveryStatus` trong bảng `orders`):

```mermaid
stateDiagram-v2
    [*] --> pending: Khách đặt hàng thành công (COD hoặc đã thanh toán)
    pending --> confirmed: Hệ thống / Nhân viên xác nhận đơn
    confirmed --> preparing: Nhân viên bấm "Nhận đơn" (Claim Order) để gom hàng
    preparing --> delivering: Nhân viên mang giỏ hàng di chuyển lên phòng khách
    delivering --> delivered_to_reception: Gửi quầy lễ tân (nếu khách yêu cầu)
    delivering --> completed: Giao tận tay khách tại cửa phòng
    delivered_to_reception --> completed: Khách nhận hàng từ quầy lễ tân
    completed --> [*]
```

---

## 2. Phân hệ Khách hàng: Xem Lịch sử Đơn hàng qua 3 Tab

### A. Giao diện người dùng
- **File**: [`OrderHistoryActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/Order/OrderHistoryActivity.kt)
- **Kiến trúc**: Sử dụng `ViewPager2` kết hợp `TabLayout` và `OrderPagerAdapter` chia làm 3 Tab trạng thái:
  - **Tab 0 (Chờ duyệt & chuẩn bị)**: Hiển thị các đơn có `deliveryStatus IN ('pending', 'confirmed', 'preparing')`.
  - **Tab 1 (Đang giao hàng)**: Hiển thị các đơn có `deliveryStatus IN ('delivering', 'delivered_to_reception')`.
  - **Tab 2 (Lịch sử hoàn thành)**: Hiển thị các đơn có `deliveryStatus = 'completed'`.

### B. Truy vấn SQL tại tầng Backend (`OrderRepositoryImpl.java`)
```sql
SELECT o.id, o.total, o.created_at, o.status, o.deliveryStatus, o.staff_id, 
       u_staff.name as staffName, h.name as hotelName, ad.room_number, 
       ad.guest_name, ad.guest_phone, ad.note,
       CONCAT('Room ', ad.room_number, ' - ', h.name) as fullAddress
FROM orders o
JOIN users u ON o.userId = u.id
LEFT JOIN address ad ON o.addressid = ad.id
LEFT JOIN hotels h ON ad.hotel_id = h.id
LEFT JOIN users u_staff ON o.staff_id = u_staff.id
WHERE u.email = ? AND [statusCondition]
ORDER BY o.created_at DESC
```
> [!NOTE]
> Khách hàng xem được tên nhân viên đang phụ trách đơn của mình (`staffName`) nhờ phép kết nối `LEFT JOIN users u_staff ON o.staff_id = u_staff.id`.

---

## 3. Phân hệ Nhân viên: Dashboard & Quy trình Nhận - Giao Đơn (Staff Workflow)

Nhân viên phục vụ tại khách sạn có giao diện chuyên trách được tối ưu cho tốc độ thao tác:

```text
 ┌────────────────────────────────────────────────────────────────────────┐
 │                      BẢNG ĐIỀU KHIỂN NHÂN VIÊN                         │
 │                (StaffDashboardActivity.kt)                             │
 │                                                                        │
 │  ┌───────────────────────┐          ┌───────────────────────┐          │
 │  │    Đơn hàng mới: 5    │          │    Đang chuẩn bị: 2   │          │
 │  │ (Bấm để xem & nhận)   │          │ (Bấm để xếp đồ)       │          │
 │  └───────────────────────┘          └───────────────────────┘          │
 │  ┌───────────────────────┐          ┌───────────────────────┐          │
 │  │    Đang đi giao: 1    │          │    Đã hoàn thành: 14  │          │
 │  │ (Bấm để giao phòng)   │          │ (Lịch sử ca trực)     │          │
 │  └───────────────────────┘          └───────────────────────┘          │
 └────────────────────────────────────────────────────────────────────────┘
```

### Bước 1: Xem số liệu ca trực (Dashboard Metrics)
- **API**: `GET /api/staff/dashboard/metrics`
- **Backend Controller**: [`StaffController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/StaffController.java)
- **Truy vấn**: Đếm số đơn theo từng trạng thái bằng hàm tổng hợp `COUNT(CASE WHEN deliveryStatus = '...' THEN 1 END)`.

### Bước 2: Nhận đơn hàng cần giao ("Claim Order")
- Khi có đơn hàng mới (`confirmed`), nhân viên mở danh sách và bấm nút **"Nhận đơn này"**:
- **API**: `POST /api/staff/orders/{id}/claim`
- **Xử lý Backend (`OrderRepositoryImpl.java`)**:
  ```sql
  UPDATE orders 
  SET staff_id = ?, deliveryStatus = 'preparing', updated_at = NOW() 
  WHERE id = ? AND (staff_id IS NULL OR staff_id = 0)
  ```
  > [!IMPORTANT]
  > Điều kiện `AND (staff_id IS NULL OR staff_id = 0)` đảm bảo **chống tranh chấp (concurrency conflict)**: Nếu 2 nhân viên cùng mở màn hình và cùng bấm nhận một đơn, chỉ nhân viên bấm trước mới nhận được đơn, nhân viên bấm sau sẽ nhận thông báo đơn đã có người nhận.

### Bước 3: Cập nhật tiến độ giao hàng
- Khi xếp đồ xong vào túi/giỏ, nhân viên chuyển sang trạng thái: **"Bắt đầu đi giao"** (`delivering`).
- Khi đứng trước cửa phòng và bàn giao cho khách (thu tiền COD nếu có), nhân viên bấm: **"Đã giao thành công"** (`completed`).
- **API**: `PUT /api/staff/orders/{id}/status`
- **Body JSON**: `{"status": "completed"}`
- **Backend tự động gửi thông báo**:
  - Ghi một thông báo mới vào bảng `notifications` của khách:
    `"Your order has been delivered! Enjoy your meal 🍕"`.
  - Khách hàng trên app sẽ thấy chuông thông báo nhảy số đỏ tức thì.

---

## 4. Phân hệ Quản trị viên: Giám sát & Gán Nhân viên thủ công (Admin Order Assignment)

Nếu có những đơn hàng đặc biệt hoặc vào giờ cao điểm nhân viên chưa kịp nhận đơn:
- Quản trị viên mở bảng điều khiển [`AdminDashboardActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/admin/AdminDashboardActivity.kt) -> Quản lý đơn hàng.
- Admin có quyền chỉ định đích danh một nhân viên đang trực đi giao đơn:
  - **API**: `PUT /api/admin/hotels/orders/{orderId}/assign/{staffId}`
  - **Controller**: `AdminHotelController.java`
  - **SQL**:
    ```sql
    UPDATE orders SET staff_id = ?, deliveryStatus = 'preparing' WHERE id = ?
    ```
