# 02 — PHÂN TÍCH LUỒNG THỰC THI: DANH SÁCH SẢN PHẨM & CHI TIẾT (PRODUCT LIST & DETAIL)

---

## Phần A — Thao tác khởi đầu

1. **Màn hình hiện tại**: [`HomeActivity.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/HomeActivity.kt) chứa [`HomeFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/HomeFragment.kt).
2. **Thao tác người dùng**:
   - Vừa đăng nhập xong hoặc mở ứng dụng, màn hình Trang chủ tự động nạp danh sách sản phẩm.
   - Hoặc người dùng kéo vuốt màn hình từ trên xuống để làm mới (`SwipeRefreshLayout`).
   - Hoặc người dùng bấm chạm vào một thẻ sản phẩm trên `RecyclerView` để xem chi tiết.
3. **View nhận sự kiện**: `binding.rvProductHome` hoặc `binding.swipeRefreshLayout`.
4. **Hàm xử lý đầu tiên**: `HomeFragment.onViewCreated()` gọi `homeViewModel.loadProducts()`.

---

## Phần B — Call Stack và Thứ tự Thực thi

### 1. Luồng Tải danh sách sản phẩm trang chủ

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1** | `HomeFragment.kt:70` | `HomeFragment` | `onViewCreated` | Vòng đời Fragment của Android | Khởi tạo giao diện, ViewModel và Adapter |
| **2** | `HomeViewModel.kt:35` | `HomeViewModel` | `loadProducts()` | `HomeFragment` dòng 85 | Khởi chạy Coroutine trên `viewModelScope` |
| **3** | `ProductRepository.kt:15` | `ProductRepository` | `getProducts()` | `HomeViewModel` dòng 38 | Gọi tầng mạng qua Retrofit |
| **4** | `ApiService.kt:64` | `ApiService` | `getHomeProducts()` | `ProductRepository` dòng 16 | Gửi HTTP GET `/api/home/products` kèm Bearer Token |
| **5** | `productController.java:26`| `productController` | `getProducts()` | Spring DispatcherServlet | Tiếp nhận request, ủy quyền cho Service |
| **6** | `productHomeSeviceImpl.java:20` | `productHomeSeviceImpl` | `getProducts()` | `productController` dòng 29 | Xử lý nghiệp vụ logic |
| **7** | `productRepositoryImpl.java:45` | `productRepositoryImpl` | `getProducts()` | Service dòng 22 | Thực thi câu lệnh SQL với JDBC |
| **8** | `HomeViewModel.kt:42` | `HomeViewModel` | `_products.postValue(...)` | Coroutine khi Retrofit trả về `isSuccessful` | Đẩy dữ liệu ra LiveData cho View |
| **9** | `HomeFragment.kt:92` | `HomeFragment` | `productAdapter.submitList(...)`| LiveData Observer | Đổ dữ liệu lên `RecyclerView` hiển thị |

---

### 2. Luồng Chuyển sang màn hình Chi tiết sản phẩm

| Bước | File | Class | Function | Mục đích |
|---|---|---|---|---|
| **1** | `ProductHomeAdapter.kt:45` | `ProductHomeAdapter` | `holder.itemView.setOnClickListener` | Bắt sự kiện người dùng bấm vào thẻ sản phẩm |
| **2** | `HomeFragment.kt:110` | `HomeFragment` | `findNavController().navigate(...)` | Chuyển Fragment kèm Bundle `productId = 15` |
| **3** | `ProductDetailFragment.kt:65`| `ProductDetailFragment` | `onViewCreated` | Lấy `productId` từ `arguments`, gọi `viewModel.loadDetail(id)` |
| **4** | `productController.java:40` | `productController` | `getProductDetail(@PathVariable id)` | Gửi HTTP GET `/api/home/products/15` |
| **5** | `productRepositoryImpl.java:90` | `productRepositoryImpl` | `getProductById(id)` & `getImagesByProductId(id)` | Truy vấn thông tin sản phẩm và danh sách ảnh slider |
| **6** | `ProductDetailFragment.kt:130`| `ProductDetailFragment` | `setupImageSlider(images)` | Đổ danh sách ảnh lên `ViewPager2` |

---

## Phần C — Giải thích Code theo Từng Dòng Thực tế

### 1. Tại Android Fragment ([`HomeFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/HomeFragment.kt))

```kotlin
// Dòng 85-98
homeViewModel.products.observe(viewLifecycleOwner) { productList ->
    if (productList != null && productList.isNotEmpty()) {
        productAdapter.submitList(productList)
        binding.rvProductHome.visibility = View.VISIBLE
        binding.tvEmptyState.visibility = View.GONE
    } else {
        binding.rvProductHome.visibility = View.GONE
        binding.tvEmptyState.visibility = View.VISIBLE
    }
    binding.swipeRefreshLayout.isRefreshing = false
}
```
- `products.observe(viewLifecycleOwner)`: Lắng nghe LiveData. Khi ViewModel tải dữ liệu xong, khối lệnh bên trong lập tức chạy trên Main Thread.
- `productAdapter.submitList(productList)`: Đẩy danh sách vào Adapter. Adapter sử dụng `DiffUtil` để so sánh sự thay đổi và chỉ vẽ lại những item có biến động, tối ưu hiệu năng mượt mà.

---

### 2. Tại Backend Repository ([`productRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/productRepositoryImpl.java))

```java
// Dòng 45-75
public List<ProductHomeDTO> getProducts() {
    List<ProductHomeDTO> list = new ArrayList<>();
    String sql = "SELECT p.id, p.name, p.price, p.quantity, p.categoryId, c.name as categoryName, " +
            "       (SELECT image_path FROM product_images WHERE product_id = p.id AND is_primary = 1 LIMIT 1) as primary_image " +
            "FROM products p " +
            "LEFT JOIN categories c ON p.categoryId = c.id " +
            "WHERE p.status = 1 " +
            "ORDER BY p.id DESC";

    try (Connection conn = DatabaseDA.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
            ProductHomeDTO p = new ProductHomeDTO();
            p.setId(rs.getInt("id"));
            p.setName(rs.getString("name"));
            p.setPrice(rs.getDouble("price"));
            p.setQuantity(rs.getInt("quantity"));
            p.setCategoryName(rs.getString("categoryName"));
            p.setImage(rs.getString("primary_image"));
            list.add(p);
        }
    }
    return list;
}
```
- `WHERE p.status = 1`: **Quy tắc nghiệp vụ**: Chỉ lấy những món hàng đang được mở bán, loại bỏ những món đã bị Admin ẩn đi hoặc xóa mềm (`status = 0`).
- `ORDER BY p.id DESC`: Đưa những sản phẩm mới nhập về lên đầu danh sách.
- Subquery `(SELECT image_path ... LIMIT 1)`: Lấy đúng 1 ảnh đại diện chính của sản phẩm để tránh làm phình to gói tin JSON truyền về điện thoại.

---

## Phần D — Truy vết Dữ liệu (Data Trace)

| Vị trí | Dữ liệu đầu vào | Xử lý | Dữ liệu đầu ra |
|---|---|---|---|
| **MySQL Database** | Bảng `products`, `product_images`, `categories` | Truy vấn SELECT JOIN lọc theo `status = 1` | `ResultSet` nhiều dòng |
| **Backend Repository** | `ResultSet` | Lặp `while (rs.next())`, ánh xạ từng cột sang Setter | `List<ProductHomeDTO>` Java |
| **Backend Controller** | `List<ProductHomeDTO>` | Bọc vào `ResponseEntity.ok(...)` | HTTP `200 OK` JSON Array `[{"id":1,"name":"Bia",...}]` |
| **Android Retrofit** | JSON Array qua mạng | Gson Converter phân tích thành | `Response<List<ProductHomeDTO>>` |
| **Android ViewModel** | `Response.body()` | Bắn giá trị qua `_products.postValue()` | `LiveData<List<ProductHomeDTO>>` |
| **Android UI** | Danh sách ProductHomeDTO | Glide nạp URL ảnh vào ImageView qua bộ nhớ Cache | Hiển thị thẻ card sản phẩm trên màn hình |

---

## Phần E — Xử lý Database

1. **Thao tác**: Đọc (`READ / SELECT`).
2. **File truy vấn**: [`productRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/productRepositoryImpl.java).
3. **Các bảng liên quan**:
   - `products`: Bảng chính chứa giá, tên, số lượng tồn kho.
   - `categories`: Bảng danh mục để lấy tên thể loại hiển thị.
   - `product_images`: Bảng ảnh để lấy ảnh đại diện chính (`is_primary = 1`).
4. **Truy vấn chi tiết 1 sản phẩm kèm bộ sưu tập ảnh**:
   ```sql
   -- Bước 1: Lấy chi tiết món hàng
   SELECT p.*, c.name as category_name FROM products p 
   LEFT JOIN categories c ON p.categoryId = c.id WHERE p.id = 15;

   -- Bước 2: Lấy toàn bộ ảnh slider của món hàng đó
   SELECT image_path FROM product_images WHERE product_id = 15;
   ```

---

## Phần F — Luồng quay về Giao diện & Hiển thị

1. **Trang chủ (`HomeFragment.kt`)**:
   - `ProductHomeAdapter` đổ các phần tử vào `item_product_home.xml`:
     - Tên sản phẩm: `tvName.text = item.name`.
     - Giá bán: Format kiểu tiền tệ Việt Nam (ví dụ: `25.000đ`).
     - Tải ảnh qua Glide:
       ```kotlin
       Glide.with(itemView.context)
           .load("http://10.0.2.2:8081/upload/" + item.image)
           .placeholder(R.drawable.logomidori)
           .into(binding.imgProduct)
       ```
2. **Trang chi tiết (`ProductDetailFragment.kt`)**:
   - `binding.viewPagerImages.adapter = ProductImageSliderAdapter(images)`.
   - `binding.tvStock.text = "Còn ${detail.quantity} sản phẩm"`.
   - Nếu `detail.quantity <= 0`:
     - Nút "Thêm vào giỏ" bị khóa (`btnAddToCart.isEnabled = false`).
     - Nút chuyển màu xám và hiện chữ "Tạm hết hàng".

---

## Phần G — Các Nhánh Lỗi và Xử lý Ngoại lệ

| Trường hợp lỗi | Nơi phát sinh | Cách xử lý trong code |
|---|---|---|
| **Sản phẩm không tồn tại (ID sai)** | `productController.java:45` | `if (productDetail == null) return ResponseEntity.notFound().build();` -> Android nhận mã `404 Not Found` |
| **Lỗi đứt kết nối CSDL MySQL** | `productController.java:54` | Khối `catch (Exception e)` bắt lỗi, trả về mã HTTP `500 Internal Server Error` |
| **Không có kết nối Internet** | `HomeViewModel.kt:50` | Bắt `Exception`, cập nhật `_errorMessage.value = "Không thể kết nối máy chủ"`, hiển thị Toast |
| **Danh sách rỗng (Chưa có sản phẩm)** | `HomeFragment.kt:95` | `if (productList.isEmpty())`: Ẩn RecyclerView, hiện `tvEmptyState` ("Chưa có sản phẩm nào") |

---

## Phần H — Tóm tắt Cách Tự Lần Code

- **Điểm bắt đầu Android**: Mở [`HomeFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/HomeFragment.kt) -> tìm hàm `loadProducts()`.
- **Lần qua tầng mạng**: Mở [`ApiService.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/api/ApiService.kt) -> tìm `@GET("home/products")`.
- **Điểm bắt đầu Backend**: Mở [`productController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/productController.java) -> tìm `@GetMapping("/products")`.
- **Điểm thực thi SQL**: Mở [`productRepositoryImpl.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Repository/impl/productRepositoryImpl.java) -> xem câu SQL `SELECT p.* FROM products p...`.
