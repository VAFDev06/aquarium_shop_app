# 07 — LUỒNG NGHIỆP VỤ SẢN PHẨM, CHI TIẾT VÀ ĐÁNH GIÁ (PRODUCT & REVIEW FLOW)

---

## 1. Tổng quan Nghiệp vụ

Phân hệ hàng hóa phục vụ khách hàng khám phá các mặt hàng tiện ích sẵn có tại khách sạn:
1. **Duyệt hàng hóa trang chủ**: Hiển thị danh mục cuộn ngang (`categories`), danh sách sản phẩm nổi bật (`products`) kèm giá bán và ảnh thumbnail.
2. **Tìm kiếm thời gian thực (Live Search)**: Lọc sản phẩm theo từ khóa tên món hàng hoặc theo danh mục lựa chọn.
3. **Chi tiết sản phẩm**: Xem toàn bộ các ảnh chụp chi tiết qua thanh trượt ảnh ngang (`ViewPager2 Slider`), kiểm tra số lượng tồn kho thực tế, đọc mô tả món hàng và xem số điểm đánh giá sao trung bình.
4. **Hệ thống Đánh giá (Review System)**: Xem các bình luận và ảnh chụp phản hồi của khách hàng khác. Khách hàng đã nhận đơn có thể chấm điểm 1-5 sao kèm tải ảnh chụp thực tế lên hệ thống.

---

## 2. Sơ đồ tuần tự Luồng Xem Sản Phẩm & Chi Tiết (Product Flow Diagram)

```mermaid
sequenceDiagram
    autonumber
    actor Customer as Khách hàng
    participant HomeUI as HomeFragment
    participant HomeVM as HomeViewModel
    participant Retrofit as RetrofitClient / ApiService
    participant Backend as productController
    participant Service as ProductHomeService / DetailService
    participant Repo as productRepositoryImpl
    participant DB as MySQL (products, product_images, categories)

    Customer->>HomeUI: Mở màn hình Home
    HomeUI->>HomeVM: fetchProducts()
    HomeVM->>Retrofit: getHomeProducts()
    Retrofit->>Backend: GET /api/home/products (Bearer Token)
    Backend->>Service: getProducts()
    Service->>Repo: getProducts()
    Repo->>DB: SELECT p.*, pi.image_path, c.name FROM products p JOIN ...
    DB-->>Repo: Trả về ResultSet danh sách mặt hàng
    Repo-->>Service: List<productEntity>
    Service-->>Backend: List<ProductHomeDTO>
    Backend-->>Retrofit: 200 OK [JSON Products]
    Retrofit-->>HomeVM: Success(data)
    HomeVM-->>HomeUI: Cập nhật LiveData products
    HomeUI->>HomeUI: ProductHomeAdapter đổ dữ liệu lên RecyclerView

    Customer->>HomeUI: Bấm vào 1 sản phẩm (ID: 15)
    HomeUI->>Customer: Điều hướng sang ProductDetailFragment(productId=15)
    Customer->>Retrofit: GET /api/home/products/15
    Retrofit->>Backend: getProductDetail(15)
    Backend->>Service: getProductDetailById(15)
    Service->>Repo: getProductById(15) & getImagesByProductId(15)
    DB-->>Repo: Thông tin chi tiết + Danh sách URL ảnh đính kèm
    Service-->>Backend: productDetailDTO
    Backend-->>Customer: 200 OK Hiển thị ViewPager Slider ảnh + Nút "Thêm vào giỏ"
```

---

## 3. Lần vết chi tiết từng bước (Step-by-Step Code Trace)

### A. Tải danh sách sản phẩm trang chủ
1. **Android View (`HomeFragment.kt`)**:
   - `onViewCreated` gọi `homeViewModel.loadProducts()`.
   - Quan sát `homeViewModel.products.observe(viewLifecycleOwner)`: Khi có dữ liệu, gọi `productAdapter.submitList(it)`.
2. **Android ViewModel (`HomeViewModel.kt`)**:
   - Khởi chạy Coroutine trên luồng IO: `viewModelScope.launch(Dispatchers.IO)`.
   - Gọi `repository.getProducts()`.
3. **Android Repository (`ProductRepository.kt`)**:
   - Gọi hàm suspend `apiService.getHomeProducts()`.
4. **Backend Controller (`productController.java`)**:
   - `@GetMapping("/api/home/products")`
   - Gọi `productHomeService.getProducts()`.
5. **Backend Service (`productHomeSeviceImpl.java`)**:
   - Gọi `productRepository.getProducts()`.
   - Chuyển đổi từ `productEntity` sang `ProductHomeDTO`.
6. **Backend Repository (`productRepositoryImpl.java`)**:
   - **SQL Thực thi**:
     ```sql
     SELECT p.id, p.name, p.price, p.quantity, p.categoryId, c.name as categoryName,
            (SELECT image_path FROM product_images WHERE product_id = p.id AND is_primary = 1 LIMIT 1) as primary_image
     FROM products p
     LEFT JOIN categories c ON p.categoryId = c.id
     WHERE p.status = 1
     ORDER BY p.id DESC
     ```
   - Lấy đúng ảnh đại diện (`is_primary = 1`) và chỉ lấy những món đang mở bán (`status = 1`).

---

### B. Xem trang Chi tiết sản phẩm & Slider ảnh
1. **Android Fragment (`ProductDetailFragment.kt`)**:
   - Nhận `productId` được gửi qua Bundle `arguments`.
   - `setupSlider()`: Cài đặt `ViewPager2` cùng `ProductImageSliderAdapter`.
   - Lắng nghe trạng thái `viewModel.productDetail`:
     - Tên sản phẩm -> `tvProductName.text`.
     - Giá bán -> Format tiền tệ VND -> `tvProductPrice.text`.
     - Tồn kho -> `tvStock.text = "Còn ${detail.quantity} sản phẩm"`.
     - Nếu `detail.quantity <= 0`: Đổi nút "Thêm vào giỏ" thành màu xám và vô hiệu hóa (`isEnabled = false`), hiện thông báo "Tạm hết hàng".
2. **Backend Repository (`productRepositoryImpl.java`)**:
   - Truy vấn 2 bước:
     1. Lấy thông tin cơ bản:
        ```sql
        SELECT p.*, c.name as category_name FROM products p 
        LEFT JOIN categories c ON p.categoryId = c.id WHERE p.id = ?
        ```
     2. Lấy toàn bộ bộ sưu tập ảnh của sản phẩm đó:
        ```sql
        SELECT image_path FROM product_images WHERE product_id = ?
        ```
   - Đóng gói danh sách URL ảnh vào `productDetailDTO.setImagePaths(images)`.

---

### C. Đánh giá sản phẩm kèm Tải ảnh chụp (Product Review)
1. **Điều kiện nghiệp vụ**: Khách hàng chỉ được đánh giá món hàng đó nếu đã từng đặt mua và đơn hàng đã ở trạng thái `completed`.
2. **Gửi đánh giá (`ReviewApiController.java`)**:
   - Endpoint: `POST /api/reviews/add`
   - Nhận dữ liệu `MultipartHttpServletRequest`:
     - `productId` (Mã món hàng).
     - `orderId` (Mã đơn hàng đã hoàn tất).
     - `rating` (Số sao từ 1 đến 5).
     - `comment` (Nội dung nhận xét).
     - `images` (Danh sách tệp ảnh đính kèm).
3. **Lưu trữ CSDL (`reviewRepositoryImpl.java`)**:
   - Lưu các file ảnh vào thư mục vật lý `upload/`.
   - Chèn dòng mới vào bảng `reviews`:
     ```sql
     INSERT INTO reviews (userId, productId, orderId, rating, comment, images, created_at)
     VALUES (?, ?, ?, ?, ?, ?, NOW())
     ```
   - Cập nhật cờ `reviewed = true` trong chi tiết đơn hàng để khách không thể spam đánh giá nhiều lần trên cùng 1 lần mua.
