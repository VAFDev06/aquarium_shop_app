package com.example.dacs3.model
import java.io.Serializable

data class AddressDTO(
    val id: Int,
    val hotelId: Int,
    val hotelName: String,
    val roomNumber: String,
    val guestName: String,
    val fullAddress: String, // Backend sẽ trả về chuỗi "Phòng xxx - Khách sạn YYY"
    var isSelected: Boolean = false // Dùng để UI biết nút Radio nào đang chọn
) : Serializable