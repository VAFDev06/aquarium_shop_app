package com.example.dacs3.model

data class ReviewDTO (
    val productId: Int,
    val reviewerName: String,
    val createdAt: String,
    val rating: Int,
    val comment: String,
    val image: String?,
    val images: List<String>? = null
) {
    val imageList: List<String>
        get() {
            if (!images.isNullOrEmpty()) return images
            if (!image.isNullOrBlank()) {
                return image.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            }
            return emptyList()
        }
}