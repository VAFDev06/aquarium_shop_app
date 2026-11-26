package com.example.dacs3.model

data class AdminOverviewData(
    val totalRevenue: Double = 0.0,
    val totalOrders: Int = 0,
    val completedOrders: Int = 0,
    val processingOrders: Int = 0,
    val customerCount: Int = 0,
    val staffCount: Int = 0,
    val hotelCount: Int = 0
)

data class PeriodRevenueItem(
    val label: String,
    val orderCount: Int,
    val revenue: Double
)

data class TopProductItem(
    val rank: Int,
    val productId: Int,
    val productName: String,
    val totalQuantity: Int,
    val totalSales: Double,
    val image: String?
)

data class AdminHotelItem(
    val id: Int,
    val name: String,
    val address: String?,
    val phone: String?,
    val imageUrl: String?,
    val description: String?,
    val status: Int = 1 // 1: Active, 0: Inactive
)

data class AdminStaffItem(
    val id: Int,
    val name: String,
    val username: String?,
    val email: String,
    val numberPhone: String?,
    val status: Int = 1,
    val roleid: Int = 2,
    val roleName: String? = "staff",
    val createdAt: String? = null,
    val avatar: String? = null
)

data class AdminUserItem(
    val id: Int,
    val name: String,
    val username: String?,
    val email: String,
    val numberPhone: String?,
    val status: Int = 1,
    val roleid: Int = 3,
    val roleName: String? = "user",
    val createdAt: String? = null,
    val avatar: String? = null
)

data class AdminBlogItem(
    val id: Int,
    val title: String,
    val description: String?,
    val content: String?,
    val image: String?,
    val categoryId: Int?,
    val status: Int = 1, // 1: Published, 0: Draft
    val author: String? = "Admin",
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class AdminOrderStatusItem(
    val status: String,
    val count: Int,
    val totalAmount: Double
)

data class AdminProductItem(
    val id: Int = 0,
    val name: String = "",
    val description: String? = null,
    val price: Double = 0.0,
    val quantity: Int = 0,
    val categoryId: Int? = null,
    val categoryName: String? = null,
    val image: String? = null,
    val images: List<String>? = null,
    val status: Int = 1,
    val createdAt: String? = null
)

data class AdminCategoryItem(
    val id: Int = 0,
    val name: String = "",
    val description: String? = null,
    val productCount: Int = 0,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class ConversationItem(
    val id: Int,
    val userId: Int,
    val userName: String?,
    val userAvatar: String?,
    val adminId: Int,
    val adminName: String?,
    val lastMessage: String?,
    val lastMessageTime: String?,
    val unreadCount: Int = 0
)
