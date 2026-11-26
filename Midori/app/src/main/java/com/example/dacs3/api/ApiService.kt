package com.example.dacs3.api

import com.example.dacs3.model.AIChatRequest
import com.example.dacs3.model.AIChatResponse
import com.example.dacs3.model.AuthResponse
import com.example.dacs3.model.BaseResponse
import com.example.dacs3.model.BlogDTO
import com.example.dacs3.model.CartItemDTO
import com.example.dacs3.model.ChatDTO
import com.example.dacs3.model.LoginRequest
import com.example.dacs3.model.OrderDTO
import com.example.dacs3.model.OrderItemDTO
import com.example.dacs3.model.ProductHomeDTO
import com.example.dacs3.model.RegisterRequest
import com.example.dacs3.model.ReviewDTO
import com.example.dacs3.model.UserProfileDTO
import com.example.dacs3.model.productDetailDTO
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // ==========================================
    // 1. AUTHENTICATION & USER PROFILE
    // ==========================================
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @GET("user/profile")
    suspend fun getUserProfile(): Response<UserProfileDTO>

    @Multipart
    @PUT("user/update-profile")
    suspend fun updateProfile(
        @Part("name") name: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part file: MultipartBody.Part?
    ): Response<AuthResponse>

    @PUT("/api/user/change-password")
    suspend fun changePassword(
        @Header("Authorization") token: String,
        @Body request: HashMap<String, String>
    ): Response<okhttp3.ResponseBody>


    // ==========================================
    // 2. SẢN PHẨM (PRODUCTS) & BLOG
    // ==========================================
    @GET("home/products")
    suspend fun getHomeProducts(): Response<List<ProductHomeDTO>>

    @GET("home/products/{id}")
    suspend fun getProductDetail(@Path("id") productId: Int): Response<productDetailDTO>

    @GET("home/products/{id}/reviews")
    suspend fun getProductReviews(@Path("id") productId: Int): Response<List<ReviewDTO>>

    @GET("/api/blogs")
    suspend fun getAllBlogs(): Response<List<BlogDTO>>


    // ==========================================
    // 3. GIỎ HÀNG (CART)
    // ==========================================
    @POST("/api/cart/add")
    suspend fun addToCart(
        @Query("productId") productId: Int,
        @Query("quantity") quantity: Int
    ): Response<okhttp3.ResponseBody>

    @GET("/api/cart/my-cart")
    suspend fun getMyCart(): Response<List<CartItemDTO>>

    @PUT("/api/cart/update")
    suspend fun updateCartQuantity(
        @Query("cartId") cartId: Int,
        @Query("quantity") quantity: Int
    ): Response<okhttp3.ResponseBody>

    @DELETE("/api/cart/remove/{cartId}")
    suspend fun removeCartItem(@Path("cartId") cartId: Int): Response<okhttp3.ResponseBody>


    // ==========================================
    // 4. QUẢN LÝ KHÁCH SẠN / ĐỊA CHỈ NHẬN HÀNG
    // ==========================================

    // ĐÃ THÊM: DTO mới dành riêng cho Khách sạn
    data class HotelDTO(val id: Int, val name: String, val address: String? = null)

    @GET("/api/user/address/my-addresses")
    suspend fun getMyAddresses(): Response<List<com.example.dacs3.model.AddressDTO>>

    // ĐÃ THÊM: API lấy danh sách Khách sạn (Thay thế cho getProvinces và getWards cũ)
    @GET("/api/user/address/hotels")
    suspend fun getHotels(): Response<List<HotelDTO>>

    @POST("/api/user/address/add")
    suspend fun addAddress(@Body request: HashMap<String, Any>): Response<okhttp3.ResponseBody>

    @PUT("/api/user/address/update")
    suspend fun updateAddress(@Body request: HashMap<String, Any>): Response<okhttp3.ResponseBody>

    @DELETE("/api/user/address/delete/{id}")
    suspend fun deleteAddress(@Path("id") id: Int): Response<okhttp3.ResponseBody>


    // ==========================================
    // 5. ĐẶT HÀNG (ORDERS) & THANH TOÁN
    // ==========================================
    @GET("/api/order/my-orders")
    suspend fun getMyOrders(@Query("status") status: Int): Response<List<OrderDTO>>

    @GET("/api/order/order-items")
    suspend fun getOrderItems(@Query("orderId") orderId: Int): Response<List<OrderItemDTO>>

    @POST("/api/order/create")
    suspend fun placeOrder(@Body request: com.example.dacs3.model.OrderRequest): Response<okhttp3.ResponseBody>

    @POST("/api/order/create-zalopay")
    suspend fun createZaloPayOrder(
        @Body request: com.example.dacs3.model.OrderRequest
    ): Response<okhttp3.ResponseBody>

    @POST("/api/order/check-zalopay")
    suspend fun checkZaloPayStatus(
        @Query("app_trans_id") appTransId: String,
        @Body request: com.example.dacs3.model.OrderRequest
    ): Response<okhttp3.ResponseBody>

    @POST("/api/payment/visa")
    suspend fun processVisaPayment(
        @Body request: Map<String, @JvmSuppressWildcards Any>
    ): Response<Map<String, Any>>


    // ==========================================
    // 6. TƯƠNG TÁC (CHAT, REVIEW, NOTIFICATION)
    // ==========================================
    @GET("/api/notifications/my-notifications")
    suspend fun getMyNotifications(
        @Header("Authorization") token: String
    ): Response<List<com.example.dacs3.model.NotificationDTO>>

    @Multipart
    @POST("/api/reviews/add")
    suspend fun addReview(
        @Part("productId") productId: okhttp3.RequestBody,
        @Part("orderId") orderId: okhttp3.RequestBody,
        @Part("rating") rating: okhttp3.RequestBody,
        @Part("comment") comment: okhttp3.RequestBody,
        @Part images: List<okhttp3.MultipartBody.Part>?
    ): Response<okhttp3.ResponseBody>

    @GET("/api/chat/admin")
    suspend fun getDefaultAdmin(): Response<Map<String, Any>>

    @GET("/api/chat/history")
    suspend fun getChatHistory(@Query("adminId") adminId: Int): Response<List<ChatDTO>>

    @POST("/api/chat/send")
    suspend fun sendMessage(@Body request: HashMap<String, Any>): Response<ChatDTO>

    @GET("/api/chat/unread-count")
    suspend fun getUnreadMessageCount(): Response<Int>

    @PUT("/api/chat/mark-read")
    suspend fun markChatAsRead(@Query("adminId") adminId: Int): Response<okhttp3.ResponseBody>

    @Multipart
    @POST("/api/chat/upload-image")
    suspend fun uploadChatImage(@Part image: MultipartBody.Part): Response<BaseResponse>

    // Admin Chat
    @GET("/api/admin/chat/conversations")
    suspend fun getAdminConversations(): Response<List<com.example.dacs3.model.ConversationItem>>

    @GET("/api/admin/chat/history")
    suspend fun getAdminChatHistory(@Query("userId") userId: Int): Response<List<ChatDTO>>

    @POST("/api/admin/chat/send")
    suspend fun sendAdminMessage(@Body request: HashMap<String, Any>): Response<ChatDTO>

    @PUT("/api/admin/chat/mark-read")
    suspend fun markAdminChatAsRead(@Query("userId") userId: Int): Response<okhttp3.ResponseBody>

    // Chat AI (Gemini)
    @POST("/api/ai-chat/ask")
    suspend fun askAIBot(
        @Body request: com.example.dacs3.model.AIChatRequest
    ): Response<com.example.dacs3.model.AIChatResponse>

    // ==========================================
    // 7. STAFF APIs
    // ==========================================
    @GET("/api/staff/dashboard/metrics")
    suspend fun getStaffDashboardMetrics(): Response<Map<String, Any>>

    @GET("/api/staff/orders/my-orders")
    suspend fun getMyClaimedOrders(): Response<List<OrderDTO>>

    @GET("/api/staff/orders")
    suspend fun getStaffOrders(
        @Query("status") status: String = "confirmed"
    ): Response<List<OrderDTO>>

    @POST("/api/staff/orders/{id}/claim")
    suspend fun claimOrder(@Path("id") orderId: Int): Response<okhttp3.ResponseBody>

    @PUT("/api/staff/orders/{id}/status")
    suspend fun updateOrderDeliveryStatus(
        @Path("id") orderId: Int,
        @Body body: HashMap<String, String>
    ): Response<okhttp3.ResponseBody>

    @GET("/api/staff/orders/{id}")
    suspend fun getStaffOrderDetail(@Path("id") orderId: Int): Response<OrderDTO>

    // ==========================================
    // 8. AI IMAGE RECOGNITION
    // ==========================================
    @Multipart
    @POST("/api/ai/recognize-image")
    suspend fun recognizeProductImage(
        @Part image: MultipartBody.Part
    ): Response<ImageRecognitionResponse>

    // ==========================================
    // 9. ADMIN APIs
    // ==========================================
    @GET("/api/admin/hotels/overview")
    suspend fun getAdminOverview(): Response<Map<String, Any>>

    @GET("/api/admin/hotels/revenue")
    suspend fun getAdminRevenue(): Response<List<Map<String, Any>>>

    @GET("/api/admin/hotels/orders")
    suspend fun getAdminOrders(): Response<List<Map<String, Any>>>

    @GET("/api/admin/hotels/staff")
    suspend fun getAdminStaff(): Response<List<Map<String, Any>>>

    @PUT("/api/admin/hotels/orders/{orderId}/assign/{staffId}")
    suspend fun assignStaffToOrder(
        @Path("orderId") orderId: Int,
        @Path("staffId") staffId: Int
    ): Response<okhttp3.ResponseBody>

    @GET("/api/admin/statistics/overview")
    suspend fun getStatisticsOverview(
        @Query("timeRange") timeRange: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null
    ): Response<Map<String, Any>>

    @GET("/api/admin/statistics/revenue/hourly")
    suspend fun getHourlyRevenue(
        @Query("date") date: String? = null
    ): Response<List<Map<String, Any>>>

    @GET("/api/admin/statistics/revenue/daily")
    suspend fun getDailyRevenue(
        @Query("timeRange") timeRange: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null
    ): Response<List<Map<String, Any>>>

    @GET("/api/admin/statistics/revenue/weekly")
    suspend fun getWeeklyRevenue(
        @Query("limit") limit: Int = 8
    ): Response<List<Map<String, Any>>>

    @GET("/api/admin/statistics/revenue/monthly")
    suspend fun getMonthlyRevenue(
        @Query("limit") limit: Int = 12
    ): Response<List<Map<String, Any>>>

    @GET("/api/admin/statistics/top-products")
    suspend fun getTopProducts(
        @Query("timeRange") timeRange: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("limit") limit: Int = 10
    ): Response<List<Map<String, Any>>>

    @GET("/api/admin/statistics/hotels")
    suspend fun getHotelStatistics(
        @Query("timeRange") timeRange: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null
    ): Response<List<Map<String, Any>>>

    @GET("/api/admin/statistics/orders")
    suspend fun getOrderStatusDistribution(
        @Query("timeRange") timeRange: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null
    ): Response<List<Map<String, Any>>>

    @GET("/api/admin/statistics/revenue")
    suspend fun getRevenueByPeriod(
        @Query("period") period: String = "daily",
        @Query("date") date: String? = null,
        @Query("timeRange") timeRange: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("limit") limit: Int = 12
    ): Response<List<Map<String, Any>>>

    @GET("/api/admin/statistics/revenue/yearly")
    suspend fun getYearlyRevenue(
        @Query("limit") limit: Int = 10
    ): Response<List<Map<String, Any>>>

    // Hotels CRUD
    @GET("/api/admin/hotels")
    suspend fun getAllAdminHotels(): Response<List<Map<String, Any>>>

    @GET("/api/admin/hotels/{id}")
    suspend fun getAdminHotelById(@Path("id") id: Int): Response<Map<String, Any>>

    @POST("/api/admin/hotels")
    suspend fun createAdminHotel(@Body hotel: Map<String, Any>): Response<Map<String, Any>>

    @PUT("/api/admin/hotels/{id}")
    suspend fun updateAdminHotel(@Path("id") id: Int, @Body hotel: Map<String, Any>): Response<Map<String, Any>>

    @DELETE("/api/admin/hotels/{id}")
    suspend fun deleteAdminHotel(@Path("id") id: Int): Response<Map<String, Any>>

    // Staff CRUD
    @GET("/api/admin/staff")
    suspend fun getAllAdminStaff(): Response<List<Map<String, Any>>>

    @GET("/api/admin/staff/{id}")
    suspend fun getAdminStaffById(@Path("id") id: Int): Response<Map<String, Any>>

    @POST("/api/admin/staff")
    suspend fun createAdminStaff(@Body staff: Map<String, Any>): Response<Map<String, Any>>

    @PUT("/api/admin/staff/{id}")
    suspend fun updateAdminStaff(@Path("id") id: Int, @Body staff: Map<String, Any>): Response<Map<String, Any>>

    @DELETE("/api/admin/staff/{id}")
    suspend fun deleteAdminStaff(@Path("id") id: Int): Response<Map<String, Any>>

    // Users CRUD
    @GET("/api/admin/users")
    suspend fun getAllAdminUsers(): Response<List<Map<String, Any>>>

    @GET("/api/admin/users/{id}")
    suspend fun getAdminUserById(@Path("id") id: Int): Response<Map<String, Any>>

    @PUT("/api/admin/users/{id}")
    suspend fun updateAdminUser(@Path("id") id: Int, @Body user: Map<String, Any>): Response<Map<String, Any>>

    @DELETE("/api/admin/users/{id}")
    suspend fun deleteAdminUser(@Path("id") id: Int): Response<Map<String, Any>>

    // Blogs CRUD
    @GET("/api/admin/blogs")
    suspend fun getAllAdminBlogs(): Response<List<Map<String, Any>>>

    @GET("/api/admin/blogs/{id}")
    suspend fun getAdminBlogById(@Path("id") id: Int): Response<Map<String, Any>>

    @Multipart
    @POST("/api/admin/blogs/upload-image")
    suspend fun uploadBlogImage(
        @Part image: MultipartBody.Part
    ): Response<Map<String, Any>>

    @POST("/api/admin/blogs")
    suspend fun createAdminBlog(@Body blog: Map<String, Any>): Response<Map<String, Any>>

    @PUT("/api/admin/blogs/{id}")
    suspend fun updateAdminBlog(@Path("id") id: Int, @Body blog: Map<String, Any>): Response<Map<String, Any>>

    @DELETE("/api/admin/blogs/{id}")
    suspend fun deleteAdminBlog(@Path("id") id: Int): Response<Map<String, Any>>

    // Products CRUD
    @GET("/api/admin/products")
    suspend fun getAllAdminProducts(): Response<List<com.example.dacs3.model.AdminProductItem>>

    @GET("/api/admin/products/categories")
    suspend fun getAdminProductCategories(): Response<List<com.example.dacs3.model.AdminCategoryItem>>

    @Multipart
    @POST("/api/admin/products")
    suspend fun createAdminProduct(
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody,
        @Part("price") price: RequestBody,
        @Part("quantity") quantity: RequestBody,
        @Part("categoryId") categoryId: RequestBody,
        @Part("status") status: RequestBody,
        @Part images: List<MultipartBody.Part>?,
        @Part imageUrls: List<MultipartBody.Part>? = null
    ): Response<com.example.dacs3.model.AdminProductItem>

    @Multipart
    @PUT("/api/admin/products/{id}")
    suspend fun updateAdminProduct(
        @Path("id") id: Int,
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody,
        @Part("price") price: RequestBody,
        @Part("quantity") quantity: RequestBody,
        @Part("categoryId") categoryId: RequestBody,
        @Part("status") status: RequestBody,
        @Part images: List<MultipartBody.Part>?,
        @Part imageUrls: List<MultipartBody.Part>? = null
    ): Response<com.example.dacs3.model.AdminProductItem>

    @DELETE("/api/admin/products/{id}")
    suspend fun deleteAdminProduct(@Path("id") id: Int): Response<okhttp3.ResponseBody>

    // Categories CRUD
    @GET("/api/admin/categories")
    suspend fun getAllCategories(): Response<List<com.example.dacs3.model.AdminCategoryItem>>

    @GET("/api/admin/categories/{id}")
    suspend fun getCategoryById(@Path("id") id: Int): Response<com.example.dacs3.model.AdminCategoryItem>

    @POST("/api/admin/categories")
    suspend fun createCategory(@Body body: Map<String, Any>): Response<Map<String, Any>>

    @PUT("/api/admin/categories/{id}")
    suspend fun updateCategory(@Path("id") id: Int, @Body body: Map<String, Any>): Response<Map<String, Any>>

    @DELETE("/api/admin/categories/{id}")
    suspend fun deleteCategory(@Path("id") id: Int): Response<okhttp3.ResponseBody>
}

data class ImageRecognitionResponse(
    val success: Boolean,
    val products: List<com.example.dacs3.model.productDetailDTO>,
    val message: String?
)