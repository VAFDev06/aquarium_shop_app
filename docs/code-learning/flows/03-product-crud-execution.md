# LUỒNG THỰC THI 03: QUẢN LÝ SẢN PHẨM CRUD (CREATE - READ - UPDATE - DELETE)

> **Phạm vi phân tích:** Luồng quản trị viên quản lý danh mục sản phẩm (CRUD): Đọc danh sách và ảnh phụ, Thêm sản phẩm kèm upload tối đa 4 ảnh (Multipart/Form-Data), Cập nhật thông tin và ảnh, Xóa sản phẩm (phân nhánh Tự động Chuyển Trạng Thái Ẩn/Soft Delete nếu đã có trong `orderdetails` hoặc Xóa Vĩnh Viễn/Hard Delete nếu chưa từng bán).
> **Mã nguồn khảo sát:**
> - Android UI: [`AdminProductManagementActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/admin/AdminProductManagementActivity.kt)
> - Android ViewModel: [`AdminProductViewModel.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/viewmodel/AdminProductViewModel.kt)
> - Android Repository: [`AdminRepository.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/repository/AdminRepository.kt)
> - Backend Controller: [`AdminProductController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AdminProductController.java)
> - Database Tables: `products`, `product_images`, `categories`, `orderdetails`.

---

## Phần A — Thao tác khởi đầu

### 1. Phân loại theo 4 thao tác CRUD

| Thao tác | Màn hình / Component | Sự kiện tiếp nhận | Function khởi đầu | Điều kiện tiên quyết |
|---|---|---|---|---|
| **READ** | `AdminProductManagementActivity` | `onCreate()` hoặc kéo `SwipeRefreshLayout` | `viewModel.loadProducts()` | Token hợp lệ, vai trò `admin` hoặc `staff` |
| **CREATE** | Nút FAB `fabAddProduct` (`+`) | `setOnClickListener` mở Dialog Thêm | `showAddEditProductDialog(null)` -> `btnSave.setOnClickListener` | Quyền Admin (Staff bị ẩn FAB: dòng 105), tên không trống, giá $\ge 0$, tồn kho $\ge 0$ |
| **UPDATE** | Item trong RecyclerView, nút Edit | Click `ivEdit` trên item | `showAddEditProductDialog(product)` -> `btnSave.setOnClickListener` | Sản phẩm đã tồn tại, quyền Admin |
| **DELETE** | Item trong RecyclerView, nút Delete | Click `ivDelete` trên item | `showDeleteConfirmDialog(product)` -> `btnPositive ("Delete")` | Quyền Admin (Staff bị ẩn nút xóa: dòng 127) |

### 2. Khai báo sự kiện thực tế trong Android

Tại [`AdminProductManagementActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/admin/AdminProductManagementActivity.kt):

```kotlin
// Dòng 102 - 108: Phân quyền Staff vs Admin
val role = tokenManager.getUserRole().lowercase().trim()
val isStaff = (role == "2" || role == "staff" || role == "role_staff")
if (isStaff) {
    binding.fabAddProduct.visibility = View.GONE
} else {
    binding.fabAddProduct.visibility = View.VISIBLE
}

// Dòng 124 - 131: Đăng ký click Edit và Delete trên từng item
adapter = AdminProductAdapter(
    products = emptyList(),
    onEditClick = { product -> showAddEditProductDialog(product) },
    onDeleteClick = if (isStaff) null else { product -> showDeleteConfirmDialog(product) }
)

// Dòng 139 - 142: Nút FAB thêm sản phẩm mới
binding.fabAddProduct.setOnClickListener {
    showAddEditProductDialog(null)
}
```

---

## Phần B — Call Stack và thứ tự thực thi

### Bảng chuỗi lời gọi hàm tổng thể

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1 (READ)** | `AdminProductManagementActivity.kt:116` | `AdminProductManagementActivity` | `viewModel.loadProducts()` | `onCreate()` | Yêu cầu ViewModel tải toàn bộ sản phẩm |
| **2 (READ)** | `AdminProductViewModel.kt:26` | `AdminProductViewModel` | `loadProducts()` | Activity | Đổi state sang `Loading`, kích hoạt coroutine |
| **3 (READ)** | `AdminRepository.kt:345` | `AdminRepository` | `getAllProducts()` | ViewModel | Gọi HTTP GET `/api/admin/products` |
| **4 (READ)** | `AdminProductController.java:49` | `AdminProductController` | `getAllProducts()` | HTTP GET Dispatcher | Truy vấn `products` kết hợp `product_images` và `categories` |
| **5 (CREATE)** | `AdminProductManagementActivity.kt:273` | `AdminProductManagementActivity` | `btnSave.setOnClickListener` | Người dùng ấn "Save" trên Dialog | Validate dữ liệu form, gom file ảnh, gọi ViewModel |
| **6 (CREATE)** | `AdminProductViewModel.kt:47` | `AdminProductViewModel` | `saveProduct(...)` | Dialog click save | Set state `Loading`, chuyển sang Repository |
| **7 (CREATE)** | `AdminRepository.kt:371` | `AdminRepository` | `saveProduct(...)` | ViewModel | Đóng gói `MultipartBody.Part` cho file ảnh và form text, gọi Retrofit |
| **8 (CREATE)** | `AdminProductController.java:128` | `AdminProductController` | `createProduct(...)` | HTTP POST `/api/admin/products` | Lưu file vào thư mục `upload/`, JDBC Insert `products`, batch insert `product_images` |
| **9 (UPDATE)** | `AdminProductController.java:247` | `AdminProductController` | `updateProduct(...)` | HTTP PUT `/api/admin/products/{id}` | Cập nhật bản ghi `products`, xóa ảnh cũ, nạp ảnh mới nếu có |
| **10 (DELETE)**| `AdminProductController.java:365` | `AdminProductController` | `deleteProduct(@PathVariable int id)` | HTTP DELETE `/api/admin/products/{id}` | Kiểm tra `orderdetails`: Soft Delete nếu đã bán, Hard Delete nếu chưa |

---

## Phần C — Giải thích Code chi tiết theo từng thao tác CRUD

---

### 1. Luồng READ — Tải danh mục sản phẩm quản trị

#### Android: Gọi API và hiển thị
Tại [`AdminProductManagementActivity.kt:152-178`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/admin/AdminProductManagementActivity.kt#L152-L178):
```kotlin
viewModel.productsState.observe(this) { state ->
    when (state) {
        is UiState.Loading -> {
            if (!binding.swipeRefreshAdminProducts.isRefreshing) {
                binding.pbAdminProducts.visibility = View.VISIBLE
            }
            binding.tvEmptyAdminProducts.visibility = View.GONE
        }
        is UiState.Success -> {
            binding.pbAdminProducts.visibility = View.GONE
            binding.swipeRefreshAdminProducts.isRefreshing = false
            val list = state.data
            adapter.updateList(list)
            if (list.isEmpty()) {
                binding.tvEmptyAdminProducts.visibility = View.VISIBLE
            } else {
                binding.tvEmptyAdminProducts.visibility = View.GONE
            }
        }
        is UiState.Error -> {
            binding.pbAdminProducts.visibility = View.GONE
            binding.swipeRefreshAdminProducts.isRefreshing = false
            Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
        }
        UiState.Idle -> {}
    }
}
```

#### Backend: Controller gom ảnh và join bảng
Tại [`AdminProductController.java:56-99`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AdminProductController.java#L56-L99):
```java
// Dòng 57 - 66: Đọc toàn bộ ảnh từ bảng product_images đưa vào Map gom theo product_id
Map<Integer, List<String>> productImagesMap = new LinkedHashMap<>();
String sqlImages = "SELECT product_id, image_path FROM product_images ORDER BY id ASC";
try (PreparedStatement psImages = conn.prepareStatement(sqlImages);
     ResultSet rsImages = psImages.executeQuery()) {
    while (rsImages.next()) {
        int pId = rsImages.getInt("product_id");
        String imgPath = rsImages.getString("image_path");
        productImagesMap.computeIfAbsent(pId, k -> new ArrayList<>()).add(imgPath);
    }
} catch (Exception ignored) {}

// Dòng 68 - 74: Truy vấn products và LEFT JOIN categories
String statusSelect = hasStatus ? "COALESCE(p.status, 1) as status" : "1 as status";
String sql = "SELECT p.id, p.name, p.description, p.price, p.quantity, p.categoryId, " +
        "       " + statusSelect + ", p.created_at, p.updated_at, " +
        "       c.name as categoryName " +
        "FROM products p " +
        "LEFT JOIN categories c ON p.categoryId = c.id " +
        "ORDER BY p.id DESC";

try (PreparedStatement ps = conn.prepareStatement(sql);
     ResultSet rs = ps.executeQuery()) {
    while (rs.next()) {
        int id = rs.getInt("id");
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("name", rs.getString("name"));
        map.put("description", rs.getString("description"));
        map.put("price", rs.getDouble("price"));
        map.put("quantity", rs.getInt("quantity"));
        map.put("categoryId", rs.getObject("categoryId"));
        map.put("categoryName", rs.getString("categoryName"));
        map.put("status", rs.getInt("status"));

        // Gắn danh sách ảnh phụ và ảnh đại diện đầu tiên
        List<String> images = productImagesMap.getOrDefault(id, new ArrayList<>());
        map.put("images", images);
        map.put("image", !images.isEmpty() ? images.get(0) : null);

        Timestamp createdAt = rs.getTimestamp("created_at");
        map.put("createdAt", createdAt != null ? createdAt.toString() : null);
        list.add(map);
    }
}
return ResponseEntity.ok(list);
```
- **Kỹ thuật tối ưu N+1 Query:** Controller không chạy vòng lặp SELECT ảnh cho từng sản phẩm một (gây chậm), mà truy vấn toàn bộ ảnh 1 lần bằng `sqlImages`, gom vào `Map<Integer, List<String>>`, sau đó gán O(1) vào từng sản phẩm trong vòng lặp `while (rs.next())`.

---

### 2. Luồng CREATE — Thêm sản phẩm kèm tải lên tối đa 4 ảnh

#### Android: Chọn ảnh & Validate form
Tại [`AdminProductManagementActivity.kt:273-316`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/admin/AdminProductManagementActivity.kt#L273-L316):
- Chụp ảnh bằng camera (`takePhotoLauncher` dòng 56) hoặc chọn thư viện (`pickGalleryMultipleLauncher` dòng 68). Bitmap được nén lưu tạm vào cache directory (`saveBitmapToTempFile` dòng 432).
- Danh sách ảnh tạm lưu trong `currentDialogImageList`.
- Người dùng nhấn nút "Save":
  1. `val name = etName.text.toString().trim()` -> kiểm tra rỗng, báo lỗi nếu rỗng.
  2. `val price = priceStr.toDoubleOrNull()` -> kiểm tra hợp lệ $\ge 0$.
  3. `val stock = stockStr.toIntOrNull()` -> kiểm tra số lượng tồn kho $\ge 0$.
  4. Lấy `newFiles = currentDialogImageList.mapNotNull { it.localFile }`.
  5. Gọi `viewModel.saveProduct(id = null, ..., imageFiles = newFiles)`.

#### Android: Đóng gói Multipart/Form-Data
Tại [`AdminRepository.kt:382-423`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/repository/AdminRepository.kt#L382-L423):
```kotlin
val plainType = "text/plain".okhttpMediaType()
val nameBody = okhttp3.RequestBody.create(plainType, name)
val descBody = okhttp3.RequestBody.create(plainType, description)
val priceBody = okhttp3.RequestBody.create(plainType, price.toString())
val qtyBody = okhttp3.RequestBody.create(plainType, quantity.toString())
val catBody = okhttp3.RequestBody.create(plainType, categoryId.toString())
val statusBody = okhttp3.RequestBody.create(plainType, status.toString())

// Tạo danh sách Part dạng MultipartBody.Part cho từng file
val imageParts = imageFiles?.map { file ->
    val fileBody = okhttp3.RequestBody.create("image/*".okhttpMediaType(), file)
    okhttp3.MultipartBody.Part.createFormData("images", file.name, fileBody)
}
```

#### Backend: Lưu file vật lý và JDBC Insert có Generated Keys
Tại [`AdminProductController.java:153-225`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AdminProductController.java#L153-L225):
```java
// 1. Thêm bản ghi sản phẩm vào bảng products
String sql = "INSERT INTO products (name, description, price, quantity, categoryId, status, created_at) " +
             "VALUES (?, ?, ?, ?, ?, ?, NOW())";

int newId = 0;
try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
    ps.setString(1, name.trim());
    ps.setString(2, description != null ? description : "");
    ps.setDouble(3, price);
    ps.setInt(4, finalQuantity);
    if (categoryId != null && categoryId > 0) {
        ps.setInt(5, categoryId);
    } else {
        ps.setNull(5, Types.INTEGER);
    }
    ps.setInt(6, status);
    ps.executeUpdate();

    // Lấy ID tự tăng vừa sinh ra
    try (ResultSet rs = ps.getGeneratedKeys()) {
        if (rs.next()) {
            newId = rs.getInt(1);
        }
    }
}

// 2. Lưu các file ảnh vật lý vào thư mục upload/
List<String> savedPaths = new ArrayList<>();
if (imageFiles != null) {
    for (MultipartFile f : imageFiles) {
        if (f != null && !f.isEmpty() && savedPaths.size() < 4) {
            savedPaths.add(saveFile(f)); // Dòng 418: copy vào thư mục upload/ với prefix thời gian
        }
    }
}

// 3. Batch insert các đường dẫn ảnh vào bảng product_images
if (newId > 0 && !savedPaths.isEmpty()) {
    String sqlImg = "INSERT INTO product_images (product_id, image_path) VALUES (?, ?)";
    try (PreparedStatement psImg = conn.prepareStatement(sqlImg)) {
        for (String path : savedPaths) {
            psImg.setInt(1, newId);
            psImg.setString(2, path);
            psImg.addBatch();
        }
        psImg.executeBatch();
    }
}
```

---

### 3. Luồng UPDATE — Chỉnh sửa sản phẩm

#### Backend: Cập nhật thông tin và đồng bộ lại ảnh
Tại [`AdminProductController.java:277-340`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AdminProductController.java#L277-L340):
```java
// 1. Cập nhật bảng products
String sql = "UPDATE products SET name = ?, description = ?, price = ?, quantity = ?, categoryId = ?, status = ?, updated_at = NOW() WHERE id = ?";
try (PreparedStatement ps = conn.prepareStatement(sql)) {
    ps.setString(1, name.trim());
    ps.setString(2, description != null ? description : "");
    ps.setDouble(3, price);
    ps.setInt(4, finalQuantity);
    // ... thiết lập categoryId và status
    ps.setInt(7, id);
    rows = ps.executeUpdate();
}

if (rows > 0) {
    // 2. Nếu admin có nạp ảnh mới hoặc thay đổi:
    if (!newPaths.isEmpty()) {
        // Xóa liên kết ảnh cũ của sản phẩm này
        try (PreparedStatement psDel = conn.prepareStatement("DELETE FROM product_images WHERE product_id = ?")) {
            psDel.setInt(1, id);
            psDel.executeUpdate();
        }
        // Thêm danh sách ảnh mới vào
        try (PreparedStatement psIns = conn.prepareStatement("INSERT INTO product_images (product_id, image_path) VALUES (?, ?)")) {
            for (String path : newPaths) {
                psIns.setInt(1, id);
                psIns.setString(2, path);
                psIns.addBatch();
            }
            psIns.executeBatch();
        }
    }
}
```

---

### 4. Luồng DELETE — Xóa sản phẩm với cơ chế Bảo toàn Toàn vẹn Lịch sử Đơn hàng

Đây là điểm kỹ thuật cao cấp trong dự án: **Không bao giờ xóa cứng một sản phẩm nếu khách hàng đã từng đặt mua sản phẩm đó**, nhằm tránh vỡ khóa ngoại và làm sai lệch báo cáo doanh thu lịch sử.

#### Backend: Kiểm tra ràng buộc và rẽ nhánh Soft Delete / Hard Delete
Tại [`AdminProductController.java:369-411`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AdminProductController.java#L369-L411):
```java
// Dòng 370: Đếm số lần sản phẩm xuất hiện trong orderdetails
String checkOrdersSql = "SELECT COUNT(*) FROM orderdetails WHERE productId = ?";
try (PreparedStatement psCheck = conn.prepareStatement(checkOrdersSql)) {
    psCheck.setInt(1, id);
    try (ResultSet rs = psCheck.executeQuery()) {
        if (rs.next() && rs.getInt(1) > 0) {
            // Nhánh 1: Sản phẩm ĐÃ CÓ trong đơn hàng -> SOFT DELETE (Vô hiệu hóa)
            String deactSql = "UPDATE products SET status = 0, quantity = 0, updated_at = NOW() WHERE id = ?";
            try (PreparedStatement psDeact = conn.prepareStatement(deactSql)) {
                psDeact.setInt(1, id);
                psDeact.executeUpdate();
            }
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "deactivated", true,
                    "message", "Product is used in orders. It has been deactivated instead of deleted."
            ));
        }
    }
}

// Nhánh 2: Sản phẩm CHƯA TỪNG được bán -> HARD DELETE (Xóa vĩnh viễn)
// Xóa các ảnh liên kết trước
try (PreparedStatement psDelImg = conn.prepareStatement("DELETE FROM product_images WHERE product_id = ?")) {
    psDelImg.setInt(1, id);
    psDelImg.executeUpdate();
}
// Xóa bản ghi trong products
try (PreparedStatement psDelProd = conn.prepareStatement("DELETE FROM products WHERE id = ?")) {
    psDelProd.setInt(1, id);
    int affected = psDelProd.executeUpdate();
    if (affected > 0) {
        return ResponseEntity.ok(Map.of("success", true, "message", "Product permanently deleted."));
    } else {
        return ResponseEntity.notFound().build();
    }
}
```

---

## Phần D — Truy vết dữ liệu qua các bước (Data Trace)

### Bảng biến đổi dữ liệu thao tác CREATE

| Vị trí | Dữ liệu đầu vào | Thao tác xử lý | Dữ liệu đầu ra |
|---|---|---|---|
| **Dialog Android** | Người dùng gõ tên: `"Cá Bảy Màu Red Dragon"`, Giá: `45000`, Kho: `20` | Kiểm tra chuỗi, parse kiểu số | `name: String`, `price: 45000.0`, `quantity: 20` |
| **Android Cache** | Bitmap camera / Uri thư viện | `bitmap.compress(JPEG, 85, out)` | File `product_1718000000.jpg` |
| **AdminRepository** | Các biến nguyên thủy & danh sách `File` | Tạo `MultipartBody.Part` tên `images` | HTTP Request header `multipart/form-data; boundary=...` |
| **AdminProductController** | `@RequestParam List<MultipartFile> imageFiles` | `Files.copy(..., StandardCopyOption.REPLACE_EXISTING)` | File lưu tại `upload/1718000000_photo.jpg` |
| **JDBC PreparedStatement** | Tham số bind qua vị trí `?` (1 -> 6) | `ps.executeUpdate()` lấy generated key | ID mới sinh: `id = 158` |
| **product_images SQL** | `productId = 158`, `image_path = "1718000000_photo.jpg"` | `psImg.addBatch()` & `executeBatch()` | Lưu bản ghi ảnh phụ |
| **Response Backend** | `Map.of("success", true, "id", 158)` | Serialize JSON `ResponseEntity.ok(resp)` | HTTP 200 JSON |
| **Android ViewModel** | `Result.success(AdminProductItem)` | `_actionState.postValue(...)` & gọi `loadProducts()` | Làm mới danh sách sản phẩm trên UI |

---

## Phần E — Xử lý Database

### 1. Bảng dữ liệu và các câu lệnh SQL thực tế

| Thao tác | Bảng tác động | Câu lệnh SQL thực tế trong mã nguồn | Mục đích |
|---|---|---|---|
| **READ (Images)** | `product_images` | `SELECT product_id, image_path FROM product_images ORDER BY id ASC` | Gom danh sách ảnh phụ theo `product_id` |
| **READ (Products)**| `products`, `categories` | `SELECT p.*, c.name as categoryName FROM products p LEFT JOIN categories c ON p.categoryId = c.id ORDER BY p.id DESC` | Đọc danh sách sản phẩm kèm tên danh mục |
| **CREATE (Prod)** | `products` | `INSERT INTO products (name, description, price, quantity, categoryId, status, created_at) VALUES (?, ?, ?, ?, ?, ?, NOW())` | Tạo sản phẩm mới |
| **CREATE (Imgs)** | `product_images` | `INSERT INTO product_images (product_id, image_path) VALUES (?, ?)` (Batch) | Lưu các ảnh của sản phẩm |
| **UPDATE (Prod)** | `products` | `UPDATE products SET name = ?, description = ?, price = ?, quantity = ?, categoryId = ?, status = ?, updated_at = NOW() WHERE id = ?` | Sửa thông tin sản phẩm |
| **UPDATE (Imgs)** | `product_images` | `DELETE FROM product_images WHERE product_id = ?` rồi `INSERT INTO ...` | Làm mới bộ sưu tập ảnh |
| **DELETE (Check)**| `orderdetails` | `SELECT COUNT(*) FROM orderdetails WHERE productId = ?` | Kiểm tra ràng buộc khóa ngoại logic |
| **SOFT DELETE** | `products` | `UPDATE products SET status = 0, quantity = 0, updated_at = NOW() WHERE id = ?` | Ẩn sản phẩm đã có đơn hàng |
| **HARD DELETE** | `product_images`, `products` | `DELETE FROM product_images WHERE product_id = ?` sau đó `DELETE FROM products WHERE id = ?` | Xóa vĩnh viễn sản phẩm chưa bán |

### 2. Phân tích Transaction và tính an toàn dữ liệu
- Khi thực hiện **Hard Delete**: Xóa bản ghi trong `product_images` trước, sau đó mới xóa `products`. Điều này đảm bảo ràng buộc khóa ngoại (Foreign Key) không bị vi phạm (foreign key constraint violation).
- Khi kiểm tra thấy `COUNT(*) FROM orderdetails > 0`, hệ thống tuyệt đối không thực thi lệnh `DELETE FROM products` vì sẽ gây lỗi SQL `1451: Cannot delete or update a parent row: a foreign key constraint fails`. Thay vào đó, việc thực thi `UPDATE products SET status = 0, quantity = 0` giữ nguyên vẹn toàn bộ dữ liệu đơn hàng cũ cho khách và kế toán.

---

## Phần F — Luồng quay về giao diện

```mermaid
sequenceDiagram
    autonumber
    actor Admin as Quản trị viên
    participant UI as AdminProductManagementActivity
    participant VM as AdminProductViewModel
    participant Repo as AdminRepository
    participant Backend as AdminProductController
    participant DB as MySQL Database

    Admin->>UI: Nhấn "Save" trên Dialog Thêm/Sửa
    UI->>VM: saveProduct(id, name, price, quantity, images...)
    VM-->>UI: Cập nhật _actionState = UiState.Loading (Hiện ProgressBar)
    VM->>Repo: saveProduct(...)
    Repo->>Backend: HTTP POST/PUT /api/admin/products (Multipart)
    Backend->>DB: INSERT/UPDATE products & product_images
    DB-->>Backend: OK (Generated ID / Affected rows)
    Backend-->>Repo: HTTP 200 (JSON success: true)
    Repo-->>VM: Result.success(...)
    VM-->>UI: _actionState = UiState.Success("Product created/updated!")
    VM->>VM: loadProducts() (Tự động tải lại danh sách mới nhất)
    VM->>Repo: getAllProducts()
    Repo->>Backend: HTTP GET /api/admin/products
    Backend->>DB: SELECT products LEFT JOIN categories
    DB-->>Backend: Result List
    Backend-->>Repo: HTTP 200 List<AdminProductItem>
    Repo-->>VM: Result.success(list)
    VM-->>UI: _productsState = UiState.Success(list)
    UI->>UI: adapter.updateList(list) -> RecyclerView cập nhật tức thì!
```

1. **Thông báo kết quả:** `actionState.observe` bắt được `UiState.Success`, ẩn ProgressBar và hiện `Toast.makeText(this, state.data, Toast.LENGTH_SHORT).show()`.
2. **Làm mới dữ liệu tự động (Auto-refresh):** Trong `saveProduct` và `deleteProduct` của ViewModel (dòng 64 và 102), sau khi thao tác thành công lập tức tự gọi `loadProducts()`. Nhờ vậy, danh sách RecyclerView được làm mới ngay mà người dùng không cần phải kéo SwipeRefresh bằng tay.

---

## Phần G — Nhánh lỗi và trường hợp ngoại lệ

| Trường hợp lỗi | Điều kiện kích hoạt | Vị trí xử lý trong mã nguồn | Kết quả trả về |
|---|---|---|---|
| **Tên sản phẩm trống** | Người dùng để trắng ô Name | `AdminProductManagementActivity.kt:280` & `AdminProductController.java:142` | Toast Android: `"Product name is required"` / HTTP 400 Bad Request |
| **Giá âm ($< 0$)** | Nhập số âm hoặc ký tự đặc biệt | `AdminProductManagementActivity.kt:286` & `AdminProductController.java:145` | Toast: `"Please enter a valid price >= 0"` / HTTP 400 |
| **Số lượng âm** | Nhập stock $< 0$ | `AdminProductManagementActivity.kt:292` & `AdminProductController.java:149` | Toast: `"Please enter a valid stock quantity >= 0"` / HTTP 400 |
| **Vượt quá 4 ảnh** | Chọn thêm ảnh khi đã có 4 ảnh | `AdminProductManagementActivity.kt:63, 255` | Toast: `"Maximum 4 images allowed"` (chặn không mở camera/gallery) |
| **Sản phẩm không tồn tại** | Sửa hoặc xóa ID đã bị xóa trước đó | `AdminProductController.java:354, 409` | HTTP 404 Not Found (`ResponseEntity.notFound().build()`) |
| **Lỗi IO khi lưu file ảnh** | Đĩa đầy hoặc thư mục `upload/` không ghi được | `AdminProductController.java:239, 412` | Bắt `Exception e`, trả HTTP 400 kèm `{"success": false, "message": e.getMessage()}` |
| **Token hết hạn** | Admin thao tác sau thời gian dài | `JwtFilter.java` & `RetrofitClient.kt` | Tự động Refresh Token hoặc chuyển hướng về `LoginActivity` |

---

## Phần H — Bảng so sánh CRUD tổng hợp & Tự lần mã nguồn

### 1. Bảng so sánh 4 thao tác CRUD trong dự án

| Thao tác | Android Entry Point | HTTP Method & URL | Controller Method | Thao tác DB chính | Cơ chế ảnh hưởng dữ liệu |
|---|---|---|---|---|---|
| **CREATE** | `fabAddProduct.setOnClickListener` | `POST /api/admin/products` | `createProduct(...)` | `INSERT products`, `INSERT product_images` | Sinh ID mới (`RETURN_GENERATED_KEYS`), lưu file vào `upload/` |
| **READ** | `onCreate()` / SwipeRefresh | `GET /api/admin/products` | `getAllProducts()` | `SELECT products LEFT JOIN categories`, `SELECT product_images` | Gom Map O(1) chống N+1 query, lấy toàn bộ sản phẩm |
| **UPDATE** | Click Edit trên Adapter | `PUT /api/admin/products/{id}` | `updateProduct(...)` | `UPDATE products`, `DELETE + INSERT product_images` | Cập nhật thuộc tính và đồng bộ lại danh sách ảnh phụ |
| **DELETE** | Click Delete trên Adapter | `DELETE /api/admin/products/{id}` | `deleteProduct(...)` | `SELECT COUNT(*) orderdetails` -> `UPDATE status=0` hoặc `DELETE` | **Bảo vệ toàn vẹn:** Soft Delete nếu đã bán, Hard Delete nếu chưa |

### 2. Tóm tắt cách tự đặt Breakpoint khi bảo vệ đồ án

1. **Điểm dừng 1 (Android Submit):** Đặt breakpoint tại [`AdminProductManagementActivity.kt:273`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/admin/AdminProductManagementActivity.kt#L273) để xem giá trị `currentDialogImageList` và các chuỗi text lấy từ EditText.
2. **Điểm dừng 2 (Backend Controller tiếp nhận):** Đặt breakpoint tại [`AdminProductController.java:128`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AdminProductController.java#L128) để xem danh sách `MultipartFile` và các `@RequestParam`.
3. **Điểm dừng 3 (Kiểm tra điều kiện Soft Delete):** Đặt breakpoint tại [`AdminProductController.java:374`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AdminProductController.java#L374) khi xóa một sản phẩm để xem giá trị `rs.getInt(1)` rẽ vào nhánh Soft Delete hay Hard Delete.

### 3. Câu hỏi phản biện đồ án thường gặp
- **Hỏi:** *"Tại sao hệ thống cho phép upload tối đa 4 ảnh và lưu trữ như thế nào?"*
  - **Trả lời:** Ở phía Android có class `ProductImageEntry` giới hạn 4 ảnh trên UI container. Phía Backend lưu file vật lý vào thư mục máy chủ `upload/` với tên file gắn timestamp (`System.currentTimeMillis() + "_" + originalName`), sau đó lưu các đường dẫn này vào bảng riêng `product_images` liên kết qua khóa ngoại `product_id`.
- **Hỏi:** *"Khi xóa một sản phẩm thì các đơn hàng cũ của khách hàng có bị mất không?"*
  - **Trả lời:** Không bị mất. Backend kiểm tra `SELECT COUNT(*) FROM orderdetails WHERE productId = ?`. Nếu sản phẩm đã từng được đặt mua, hệ thống chỉ chạy lệnh Soft Delete (`UPDATE products SET status = 0, quantity = 0`), giữ nguyên vẹn chi tiết đơn hàng cũ và khóa ngoại.
