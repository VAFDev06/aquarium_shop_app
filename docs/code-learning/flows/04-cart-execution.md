# LUỒNG THỰC THI 04: QUẢN LÝ GIỎ HÀNG (CART MANAGEMENT)

> **Phạm vi phân tích:** Luồng người dùng tương tác với giỏ hàng: Thêm sản phẩm vào giỏ từ màn hình Chi tiết sản phẩm, Tải danh sách giỏ hàng theo tài khoản đăng nhập (JWT), Tăng/giảm số lượng (+/-) đồng bộ máy chủ và kiểm tra tồn kho, Chọn/bỏ chọn từng món hoặc Chọn tất cả (Select All), Tính tổng tiền động tức thì, Xóa món khỏi giỏ hàng, và Chuyển các món được chọn sang màn hình Đặt hàng (Checkout).
> **Mã nguồn khảo sát:**
> - Android UI: [`CartActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/cart/CartActivity.kt), [`ProductDetailFragment.kt:208`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/ProductDetailFragment.kt#L208)
> - Android Adapter: [`CartAdapter.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/adapter/CartAdapter.kt)
> - Backend Controller: [`CartController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/CartController.java)
> - Backend Repositories: [`CartRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/CartRepositoryImpl.java), [`UserRepositoryImpl.java:249`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/UserRepositoryImpl.java#L249)
> - Database Tables: `cart`, `products`, `product_images`, `users`.

---

## Phần A — Thao tác khởi đầu

### 1. Bảng các thao tác của người dùng trong luồng Giỏ hàng

| Thao tác người dùng | Giao diện tiếp nhận | Sự kiện kích hoạt | Function đầu tiên được gọi | Điều kiện thỏa mãn |
|---|---|---|---|---|
| **Thêm vào giỏ hàng** | `ProductDetailFragment` | Click `btnAddToCart` | `addToCart(productId, qty)` | Số lượng chọn $> 0$, đã đăng nhập có JWT |
| **Xem danh sách giỏ** | Header icon / Menu | Mở `CartActivity` | `loadCartData()` | `onCreate()` của `CartActivity` |
| **Tăng/giảm số lượng** | Item trong `CartAdapter` | Click `btnCartPlus` / `btnCartMinus` | `holder.btnPlus.setOnClickListener` -> `onQuantityChanged(item)` | `newQty >= 1`, không vượt quá tồn kho |
| **Chọn/bỏ chọn 1 item**| CheckBox item | Click `cbCartItem` | `onTotalChanged()` -> `calculateTotal()` | Thay đổi trạng thái `item.isSelected` |
| **Chọn tất cả (Select All)**| Bottom Bar CheckBox | Check `cbSelectAll` | `setOnCheckedChangeListener` -> duyệt list | Thay đổi toàn bộ `item.isSelected` |
| **Xóa món khỏi giỏ** | Icon thùng rác item | Click `btnDeleteCartItem` | `onDeleteClick(...)` -> `deleteCartItem(...)` | Xác nhận Dialog "Remove" |
| **Bấm Thanh toán** | Nút Checkout | Click `btnCheckout` | `btnCheckout.setOnClickListener` | Ít nhất 1 món có `isSelected == true` |

### 2. Khai báo sự kiện thực tế trong Android

Tại [`CartActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/cart/CartActivity.kt):
```kotlin
// Dòng 32 - 40: CheckBox "Select All"
binding.cbSelectAll.setOnCheckedChangeListener { _, isChecked ->
    cartList.forEach { it.isSelected = isChecked }
    if (::cartAdapter.isInitialized) {
        cartAdapter.notifyDataSetChanged()
    }
    calculateTotal()
}

// Dòng 42 - 75: Nút "Checkout (X)" chuyển sang CheckoutActivity
binding.btnCheckout.setOnClickListener {
    val selectedItems = cartList.filter { it.isSelected }
    if (selectedItems.isEmpty()) {
        Toast.makeText(this, "Please select products to purchase!", Toast.LENGTH_SHORT).show()
        return@setOnClickListener
    }
    val itemsToCheckout = ArrayList(selectedItems)
    var total = 0.0
    itemsToCheckout.forEach { total += (it.price * it.quantity) }

    val intent = Intent(this, CheckoutActivity::class.java).apply {
        putExtra("SELECTED_ITEMS", itemsToCheckout)
        putExtra("TOTAL_AMOUNT", total)
    }
    startActivity(intent)
}
```

---

## Phần B — Call Stack và thứ tự thực thi

### Bảng chuỗi lời gọi hàm tổng thể

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1 (ADD)** | `ProductDetailFragment.kt:208` | `ProductDetailFragment` | `addToCart(productId, qty)` | Click nút "Add to Cart" | Gửi yêu cầu thêm sản phẩm vào giỏ |
| **2 (ADD)** | `CartController.java:37` | `CartController` | `addToCart(productId, quantity)` | HTTP POST `/api/cart/add` | Lấy userId từ JWT context, chuyển xuống Repository |
| **3 (ADD)** | `CartRepositoryImpl.java:20` | `CartRepositoryImpl` | `addToCart(userId, prodId, qty)` | CartController | Kiểm tra tồn kho, kiểm tra bản ghi cũ trong `cart` |
| **4 (READ)**| `CartActivity.kt:80` | `CartActivity` | `loadCartData()` | `onCreate()` | Bắt đầu tải danh sách giỏ hàng |
| **5 (READ)**| `CartController.java:65` | `CartController` | `getMyCart()` | HTTP GET `/api/cart/my-cart` | Truy vấn giỏ hàng của `userId` hiện tại |
| **6 (READ)**| `CartRepositoryImpl.java:84` | `CartRepositoryImpl` | `getMyCart(userId)` | CartController | SQL JOIN `cart`, `products`, `product_images` |
| **7 (READ)**| `CartActivity.kt:93` | `CartActivity` | Khởi tạo `CartAdapter` | Nhận List<CartItemDTO> | Gắn listener callback, gọi `calculateTotal()` |
| **8 (QTY)** | `CartAdapter.kt:76` | `CartAdapter` | `btnPlus.setOnClickListener` | Người dùng ấn `+` | Tăng số lượng tại chỗ, gọi `onQuantityChanged` |
| **9 (QTY)** | `CartActivity.kt:129` | `CartActivity` | `updateCartQuantityAPI(cartId, qty)` | `onQuantityChanged` | Gửi HTTP PUT `/api/cart/update` |
| **10 (QTY)**| `UserRepositoryImpl.java:249` | `UserRepositoryImpl` | `updateCartQuantity(cartId, qty)` | CartController | Kiểm tra số lượng tồn kho `quantity > stock` |
| **11 (DEL)**| `CartActivity.kt:162` | `CartActivity` | `deleteCartItem(item, pos)` | Click icon Delete trên item | Hiện AlertDialog xác nhận, gọi HTTP DELETE |
| **12 (DEL)**| `CartRepositoryImpl.java:114` | `CartRepositoryImpl` | `removeCartItem(cartId)` | CartController | `DELETE FROM cart WHERE id = ?` |

---

## Phần C — Giải thích Code chi tiết theo từng chức năng giỏ hàng

---

### 1. Luồng Thêm vào giỏ hàng (Add to Cart)

#### Phía Backend: Lấy `userId` từ JWT Token và kiểm tra kho
Tại [`CartController.java:25-54`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/CartController.java#L25-L54):
```java
// Dòng 25 - 33: Trích xuất danh tính an toàn từ Spring Security Context
private int getCurrentUserId() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    String email = authentication.getName();
    return userRepository.findByEmail(email).getId();
}

// Dòng 36 - 54: Tiếp nhận request POST
@PostMapping("/add")
public ResponseEntity<?> addToCart(
        @RequestParam("productId") int productId,
        @RequestParam("quantity") int quantity) {
    try {
        int userId = getCurrentUserId();
        cartRepository.addToCart(userId, productId, quantity);
        return ResponseEntity.ok("Product added to cart successfully!");
    } catch (Exception e) {
        return ResponseEntity.badRequest().body("Error: " + e.getMessage());
    }
}
```

#### Phía Database Repository: Chống mua vượt tồn kho và cộng dồn số lượng
Tại [`CartRepositoryImpl.java:20-75`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/CartRepositoryImpl.java#L20-L75):
```java
public void addToCart(int userId, int productId, int quantity) {
    if (quantity < 1) {
        throw new IllegalArgumentException("Quantity must be at least 1.");
    }
    try (Connection conn = DatabaseDA.getConnection()) {
        // 1. Kiểm tra số lượng hàng thực tế còn trong kho
        String stockSql = "SELECT name, quantity FROM products WHERE id = ?";
        int currentStock = 0;
        try (PreparedStatement psStock = conn.prepareStatement(stockSql)) {
            psStock.setInt(1, productId);
            try (ResultSet rs = psStock.executeQuery()) {
                if (rs.next()) {
                    currentStock = rs.getInt("quantity");
                } else {
                    throw new IllegalArgumentException("Product not found");
                }
            }
        }

        // 2. Kiểm tra xem người này đã có sản phẩm này trong giỏ hàng chưa
        int existingCartId = -1;
        int existingCartQty = 0;
        String cartSql = "SELECT id, quantity FROM cart WHERE userId = ? AND productId = ?";
        try (PreparedStatement psCart = conn.prepareStatement(cartSql)) {
            psCart.setInt(1, userId);
            psCart.setInt(2, productId);
            try (ResultSet rs = psCart.executeQuery()) {
                if (rs.next()) {
                    existingCartId = rs.getInt("id");
                    existingCartQty = rs.getInt("quantity");
                }
            }
        }

        // 3. Nghiệp vụ: Tổng số lượng trong giỏ + số lượng muốn thêm KHÔNG ĐƯỢC vượt quá tồn kho
        if (existingCartQty + quantity > currentStock) {
            throw new IllegalStateException("Only " + currentStock + " items are available in stock.");
        }

        // 4. Nếu đã có trong giỏ -> UPDATE cộng dồn số lượng. Nếu chưa có -> INSERT mới!
        if (existingCartId != -1) {
            String sql = "UPDATE cart SET quantity = quantity + ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, quantity);
                ps.setInt(2, existingCartId);
                ps.executeUpdate();
            }
        } else {
            String sql = "INSERT INTO cart (userId, productId, quantity) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, productId);
                ps.setInt(3, quantity);
                ps.executeUpdate();
            }
        }
    }
}
```
- **Ý nghĩa cấu trúc:** Bảng `cart` có ràng buộc `UNIQUE KEY unique_user_product (userId, productId)`. Logic kiểm tra `existingCartId != -1` đảm bảo hệ thống không bị lỗi trùng khóa (Duplicate Key Error) mà tự động cộng dồn số lượng một cách mượt mà.

---

### 2. Luồng Tải danh sách giỏ hàng (Get My Cart)

#### Phía Backend: Truy vấn JOIN 3 bảng
Tại [`CartRepositoryImpl.java:84-112`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/CartRepositoryImpl.java#L84-L112):
```java
String sql = "SELECT c.id as cartId, c.quantity, p.id as productId, p.name, p.price, " +
        "       (SELECT image_path FROM product_images WHERE product_id = p.id LIMIT 1) as image_path " +
        "FROM cart c " +
        "JOIN products p ON c.productId = p.id " +
        "WHERE c.userId = ?";
```
- Truy vấn lấy thông tin thời gian thực của sản phẩm (tên, giá hiện tại từ bảng `products`), số lượng đặt mua từ bảng `cart`, và đường dẫn ảnh đại diện đầu tiên từ `product_images`.

#### Phía Android: Hiển thị và khởi tạo bộ điều khiển
Tại [`CartActivity.kt:80-127`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/cart/CartActivity.kt#L80-L127):
```kotlin
val response = RetrofitClient.getInstance(this@CartActivity).getMyCart()
if (response.isSuccessful && response.body() != null) {
    cartList.clear()
    cartList.addAll(response.body()!!)

    cartAdapter = CartAdapter(
        cartList,
        onTotalChanged = {
            calculateTotal()
            checkIfAllSelected()
        },
        onDeleteClick = { itemToDelete, position ->
            deleteCartItem(itemToDelete, position)
        },
        onQuantityChanged = { updatedItem ->
            updateCartQuantityAPI(updatedItem.cartId, updatedItem.quantity)
        }
    )
    binding.rvCart.adapter = cartAdapter
    calculateTotal()
}
```

---

### 3. Luồng Tăng/Giảm số lượng (+ / -) và tính tiền thời gian thực

#### Phía Android: Phản hồi UI tức thì trong `CartAdapter.kt`
Tại [`CartAdapter.kt:65-83`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/adapter/CartAdapter.kt#L65-L83):
```kotlin
holder.btnMinus.setOnClickListener {
    val current = holder.etQty.text.toString().trim().toIntOrNull() ?: item.quantity
    if (current > 1) {
        val newQty = current - 1
        item.quantity = newQty
        holder.etQty.setText(newQty.toString())
        if (item.isSelected) onTotalChanged()
        onQuantityChanged(item)
    }
}

holder.btnPlus.setOnClickListener {
    val current = holder.etQty.text.toString().trim().toIntOrNull() ?: item.quantity
    val newQty = current + 1
    item.quantity = newQty
    holder.etQty.setText(newQty.toString())
    if (item.isSelected) onTotalChanged()
    onQuantityChanged(item)
}
```
- Khi bấm `+` hoặc `-`:
  1. `item.quantity` trong danh sách bộ nhớ được cập nhật ngay.
  2. Giao diện EditText cập nhật số mới mà không cần reload toàn bộ RecyclerView.
  3. Nếu món hàng đang được tích chọn (`item.isSelected == true`), hàm `onTotalChanged()` lập tức được kích hoạt để tính lại tổng tiền thanh toán hiển thị ở thanh bottom bar.
  4. Hàm `onQuantityChanged(item)` được kích hoạt để chạy coroutine gọi API đồng bộ xuống Database Backend.

#### Phía Backend: Kiểm tra vượt tồn kho khi cập nhật
Tại [`UserRepositoryImpl.java:249-275`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/UserRepositoryImpl.java#L249-L275):
```java
public boolean updateCartQuantity(int cartId, int quantity) {
    if (quantity < 1) {
        throw new IllegalArgumentException("Quantity must be at least 1.");
    }
    String sqlCheck = "SELECT p.name, p.quantity as stock FROM cart c JOIN products p ON c.productId = p.id WHERE c.id = ?";
    try (Connection conn = DatabaseDA.getConnection()) {
        try (PreparedStatement psCheck = conn.prepareStatement(sqlCheck)) {
            psCheck.setInt(1, cartId);
            try (ResultSet rs = psCheck.executeQuery()) {
                if (rs.next()) {
                    int stock = rs.getInt("stock");
                    if (quantity > stock) {
                        throw new IllegalStateException("Only " + stock + " items are available.");
                    }
                } else {
                    return false;
                }
            }
        }

        String sql = "UPDATE cart SET quantity = ?, updated_at = NOW() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, cartId);
            return ps.executeUpdate() > 0;
        }
    }
}
```

---

### 4. Thuật toán Tính Tổng Tiền và Trạng Thái "Select All"

Tại [`CartActivity.kt:223-265`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/cart/CartActivity.kt#L223-L265):
```kotlin
private fun calculateTotal() {
    var totalAmount = 0.0
    var totalItems = 0

    for (item in cartList) {
        if (item.isSelected) {
            totalAmount += (item.price * item.quantity)
            totalItems++
        }
    }

    binding.tvCartTotal.text = "${String.format("%,.0f", totalAmount)}đ"
    binding.btnCheckout.text = "Checkout ($totalItems)"
}

private fun checkIfAllSelected() {
    // Tạm thời gỡ listener để tránh kích hoạt sự kiện vòng lặp vô tận (infinite loop)
    binding.cbSelectAll.setOnCheckedChangeListener(null)

    // Tự động tích "Select All" nếu tất cả các món trong giỏ đều đang được chọn
    binding.cbSelectAll.isChecked = cartList.isNotEmpty() && cartList.all { it.isSelected }

    // Gắn lại listener sau khi đã set trạng thái
    binding.cbSelectAll.setOnCheckedChangeListener { _, isChecked ->
        cartList.forEach { it.isSelected = isChecked }
        cartAdapter.notifyDataSetChanged()
        calculateTotal()
    }
}
```
- **Kỹ thuật quan trọng:** Khi người dùng tích hoặc bỏ tích một sản phẩm riêng lẻ, hàm `checkIfAllSelected()` được gọi. Ta phải gọi `setOnCheckedChangeListener(null)` trước khi gán `isChecked`, nếu không sự kiện `cbSelectAll` sẽ bắn ra và ghi đè trạng thái của tất cả các món khác.

---

### 5. Luồng Xóa món khỏi giỏ hàng (Remove Cart Item)

Tại [`CartActivity.kt:162-221`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/cart/CartActivity.kt#L162-L221):
```kotlin
val response = RetrofitClient.getInstance(this@CartActivity).removeCartItem(item.cartId)
if (response.isSuccessful) {
    cartList.removeAt(position)
    cartAdapter.notifyItemRemoved(position)
    cartAdapter.notifyItemRangeChanged(position, cartList.size)
    calculateTotal()
    checkIfAllSelected()
    Toast.makeText(this@CartActivity, "Product removed", Toast.LENGTH_SHORT).show()
}
```
- **Cơ chế Animation của RecyclerView:** Thay vì gọi `notifyDataSetChanged()` gây chớp giật toàn bộ danh sách, code gọi `notifyItemRemoved(position)` kết hợp `notifyItemRangeChanged(position, cartList.size)`. Item bị xóa sẽ lướt mờ đi với animation mượt mà, đồng thời tổng tiền được tính lại tức thì.

---

## Phần D — Truy vết dữ liệu qua các bước (Data Trace)

| Vị trí | Dữ liệu đầu vào | Thao tác xử lý | Dữ liệu đầu ra |
|---|---|---|---|
| **Product Detail** | `productId = 12`, `quantity = 2` | Click Add To Cart, gửi query params | HTTP Request POST `/api/cart/add?productId=12&quantity=2` |
| **Security Context** | Header `Authorization: Bearer eyJhbG...` | `JwtFilter` giải mã email -> tìm User | `userId = 5` |
| **Database `cart`** | `userId = 5`, `productId = 12`, `qty = 2` | Kiểm tra tồn kho $20 \ge 2$, `INSERT INTO cart` | Bản ghi ID `cartId = 88` |
| **CartActivity API** | Gọi `GET /api/cart/my-cart` | Truy vấn JOIN `cart` & `products` | `List<CartItemDTO>` (mỗi item có `cartId, name, price, quantity`) |
| **CartAdapter** | Người dùng ấn `+` trên item | `item.quantity = 3`, `isSelected = true` | `calculateTotal()` cập nhật `tvCartTotal` |
| **Sync API** | `cartId = 88`, `newQty = 3` | Gọi `PUT /api/cart/update?cartId=88&quantity=3` | Backend cập nhật `quantity = 3` trong DB |
| **Chuyển Checkout**| 2 món được tích chọn (`isSelected == true`) | Gom vào `ArrayList<CartItemDTO>`, tính `totalAmount` | `Intent.putExtra("SELECTED_ITEMS", itemsToCheckout)` |

---

## Phần E — Xử lý Database

### 1. Bảng dữ liệu và các câu lệnh SQL thực tế

| Thao tác | Bảng tác động | Câu lệnh SQL thực tế | Mục đích |
|---|---|---|---|
| **Check Stock** | `products` | `SELECT name, quantity FROM products WHERE id = ?` | Kiểm tra số lượng tồn kho trước khi cho thêm vào giỏ |
| **Check Existing** | `cart` | `SELECT id, quantity FROM cart WHERE userId = ? AND productId = ?` | Tìm xem sản phẩm đã có trong giỏ của user chưa |
| **Add Quantity** | `cart` | `UPDATE cart SET quantity = quantity + ? WHERE id = ?` | Cộng dồn số lượng nếu đã có món trong giỏ |
| **Insert New** | `cart` | `INSERT INTO cart (userId, productId, quantity) VALUES (?, ?, ?)` | Thêm bản ghi giỏ hàng mới |
| **Get My Cart** | `cart`, `products`, `product_images` | `SELECT c.id as cartId, c.quantity, p.id as productId, p.name, p.price, (SELECT image_path FROM product_images WHERE product_id = p.id LIMIT 1) as image_path FROM cart c JOIN products p ON c.productId = p.id WHERE c.userId = ?` | Lấy toàn bộ giỏ hàng kèm thông tin giá và ảnh mới nhất |
| **Update Quantity**| `products`, `cart` | `SELECT p.name, p.quantity as stock FROM cart c JOIN products p ON c.productId = p.id WHERE c.id = ?` sau đó `UPDATE cart SET quantity = ?, updated_at = NOW() WHERE id = ?` | Kiểm tra tồn kho rồi cập nhật số lượng mới |
| **Delete Item** | `cart` | `DELETE FROM cart WHERE id = ?` | Xóa món khỏi giỏ hàng |

### 2. Ràng buộc toàn vẹn cơ sở dữ liệu
- **Ràng buộc duy nhất:** `UNIQUE KEY unique_user_product (userId, productId)` trên bảng `cart`. Ràng buộc này ngăn chặn 1 user có 2 dòng riêng biệt cho cùng 1 sản phẩm.
- **Ràng buộc khóa ngoại:** `FOREIGN KEY (userId) REFERENCES users(id)` và `FOREIGN KEY (productId) REFERENCES products(id) ON DELETE CASCADE`. Nếu tài khoản bị xóa hoặc sản phẩm bị xóa cứng (hard delete), bản ghi trong giỏ hàng sẽ tự động bị xóa dọn dẹp theo.

---

## Phần F — Luồng quay về giao diện

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng
    participant UI as CartActivity
    participant Adapter as CartAdapter
    participant Client as RetrofitClient
    participant Controller as CartController
    participant Repo as CartRepositoryImpl
    participant DB as MySQL Database

    User->>UI: Mở màn hình Giỏ hàng
    UI->>Client: getMyCart()
    Client->>Controller: HTTP GET /api/cart/my-cart (JWT)
    Controller->>Repo: getMyCart(userId)
    Repo->>DB: SELECT c.*, p.name, p.price FROM cart c JOIN products p...
    DB-->>Repo: ResultSet (danh sách món hàng)
    Repo-->>Controller: List<CartItemDTO>
    Controller-->>Client: HTTP 200 JSON
    Client-->>UI: cartList = response.body()
    UI->>Adapter: Gắn adapter với cartList
    UI->>UI: calculateTotal() -> Hiện tổng tiền 0đ (mặc định chưa tích chọn)

    User->>Adapter: Bấm Checkbox chọn món 1
    Adapter->>Adapter: item.isSelected = true
    Adapter->>UI: onTotalChanged()
    UI->>UI: calculateTotal() -> Duyệt item: Tổng tiền tăng lên!
    UI->>UI: checkIfAllSelected() -> Cập nhật Checkbox "Select All"

    User->>Adapter: Bấm nút [+] tăng số lượng từ 1 lên 2
    Adapter->>Adapter: item.quantity = 2
    Adapter->>UI: onTotalChanged() -> Tổng tiền nhân đôi tức thì!
    Adapter->>UI: onQuantityChanged(item)
    UI->>Client: updateCartQuantity(cartId, 2)
    Client->>Controller: HTTP PUT /api/cart/update
    Controller->>DB: UPDATE cart SET quantity = 2 WHERE id = cartId
    DB-->>Controller: OK (1 row updated)
```

---

## Phần G — Nhánh lỗi và trường hợp ngoại lệ

| Trường hợp lỗi | Điều kiện kích hoạt | Vị trí xử lý trong mã nguồn | Hành vi chương trình |
|---|---|---|---|
| **Thêm số lượng $< 1$** | Gọi API với quantity $\le 0$ | `CartRepositoryImpl.java:21` | Ném `IllegalArgumentException("Quantity must be at least 1.")` -> HTTP 400 |
| **Vượt quá tồn kho** | Số lượng trong giỏ + thêm mới $>$ tồn kho `products.quantity` | `CartRepositoryImpl.java:56` & `UserRepositoryImpl.java:260` | Ném `IllegalStateException("Only X items are available in stock.")` -> HTTP 400 kèm thông báo rõ ràng |
| **Sản phẩm không tồn tại**| `productId` không có trong bảng `products` | `CartRepositoryImpl.java:36` | Ném `IllegalArgumentException("Product not found")` |
| **Không chọn món nào mà bấm Checkout** | `cartList.filter { it.isSelected }.isEmpty()` | `CartActivity.kt:46-53` | Báo Toast: `"Please select products to purchase!"` và chặn không cho chuyển màn hình |
| **Lỗi mạng khi cập nhật số lượng** | Mất kết nối internet khi ấn `+` hoặc `-` | `CartActivity.kt:151-158` | Báo Toast: `"Network error while updating quantity"`. Số lượng hiển thị tạm thời trên UI có thể bị lệch nếu không reload |
| **Chưa đăng nhập** | Không có JWT trong SharedPreferences | `JwtFilter.java` | Trả về HTTP 401/403 Unauthorized |

---

## Phần H — Tóm tắt cách tự lần code và câu hỏi phản biện

### 1. Trình tự đặt Breakpoint khi gỡ lỗi Giỏ hàng
1. **Điểm dừng 1 (Tính tiền UI):** Đặt breakpoint tại [`CartActivity.kt:225`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/cart/CartActivity.kt#L225) trong hàm `calculateTotal()`. Thao tác tích chọn hoặc bấm `+` trên điện thoại để xem biến `totalAmount` được cộng dồn như thế nào.
2. **Điểm dừng 2 (Kiểm tra kho Backend):** Đặt breakpoint tại [`CartRepositoryImpl.java:56`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/CartRepositoryImpl.java#L56) khi thêm vào giỏ. Quan sát biến `currentStock` và `existingCartQty + quantity`.
3. **Điểm dừng 3 (Truy vấn giỏ hàng):** Đặt breakpoint tại [`CartRepositoryImpl.java:98`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/CartRepositoryImpl.java#L98) để theo dõi dữ liệu JOIN giữa bảng `cart` và bảng `products`.

### 2. Câu hỏi phản biện đồ án thường gặp
- **Hỏi:** *"Tại sao bảng cart không lưu trường price (giá sản phẩm) mà phải JOIN sang bảng products?"*
  - **Trả lời:** Đây là nguyên tắc chuẩn hóa cơ sở dữ liệu (Database Normalization). Giá sản phẩm có thể được Admin điều chỉnh cập nhật theo thời gian. Nếu lưu cứng giá trong bảng `cart`, giá có thể bị cũ (stale price). Khi người dùng mở giỏ hàng, việc `JOIN products p ON c.productId = p.id` đảm bảo khách hàng luôn nhìn thấy giá bán mới nhất trước khi quyết định đặt hàng.
- **Hỏi:** *"Làm sao hệ thống xử lý khi một người dùng nhấn thêm một sản phẩm đã có sẵn trong giỏ?"*
  - **Trả lời:** Trong `CartRepositoryImpl.addToCart`, trước khi lưu, hệ thống thực hiện câu truy vấn `SELECT id, quantity FROM cart WHERE userId = ? AND productId = ?`. Nếu tìm thấy `existingCartId != -1`, hệ thống chạy lệnh `UPDATE cart SET quantity = quantity + ? WHERE id = ?` thay vì lệnh INSERT, giúp cộng dồn số lượng và tránh vi phạm ràng buộc UNIQUE của bảng `cart`.
