package com.example.dacs3.model

data class OrderDTO(
    val id: Int,
    val totalPrice: Double,
    val status: Int = 0,
    val orderDate: String,
    val productName: String? = null,
    val productImage: String? = null,
    val addressDetail: String? = null,
    val paymentStatus: String? = null,
    val deliveryStatusStr: String? = null,
    val hotelName: String? = null,
    val roomNumber: String? = null,
    val guestName: String? = null,
    val guestPhone: String? = null,
    val staffId: Int? = null,
    val staffName: String? = null,
    val note: String? = null,
    val items: List<OrderItemDTO>? = null
)