package com.example.dacs3.repository

import com.example.dacs3.api.ApiService
import com.example.dacs3.model.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull

class AdminRepository(private val apiService: ApiService) {

    suspend fun getOverview(timeRange: String? = null, from: String? = null, to: String? = null): Result<AdminOverviewData> {
        return try {
            val response = apiService.getStatisticsOverview(timeRange, from, to)
            if (response.isSuccessful && response.body() != null) {
                val map = response.body()!!
                val data = AdminOverviewData(
                    totalRevenue = (map["totalRevenue"] as? Number)?.toDouble() ?: 0.0,
                    totalOrders = (map["totalOrders"] as? Number)?.toInt() ?: 0,
                    completedOrders = (map["completedOrders"] as? Number)?.toInt() ?: 0,
                    processingOrders = (map["processingOrders"] as? Number)?.toInt() ?: 0,
                    customerCount = (map["customerCount"] as? Number)?.toInt() ?: 0,
                    staffCount = (map["staffCount"] as? Number)?.toInt() ?: 0,
                    hotelCount = (map["hotelCount"] as? Number)?.toInt() ?: 0
                )
                Result.success(data)
            } else {
                Result.failure(Exception("Failed to fetch overview: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRevenueByPeriod(period: String, date: String? = null, timeRange: String? = null, from: String? = null, to: String? = null): Result<List<PeriodRevenueItem>> {
        return try {
            val response = apiService.getRevenueByPeriod(period = period, date = date, timeRange = timeRange, from = from, to = to)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.map { map ->
                    val label = (map["hour"] ?: map["date"] ?: map["month"] ?: map["year"] ?: map["yearWeek"] ?: "").toString()
                    val orderCount = (map["orderCount"] as? Number)?.toInt() ?: 0
                    val revenue = (map["revenue"] as? Number)?.toDouble() ?: 0.0
                    PeriodRevenueItem(label = label, orderCount = orderCount, revenue = revenue)
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Failed to fetch revenue: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTopProducts(timeRange: String? = null, from: String? = null, to: String? = null, limit: Int = 10): Result<List<TopProductItem>> {
        return try {
            val response = apiService.getTopProducts(timeRange, from, to, limit)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.map { map ->
                    TopProductItem(
                        rank = (map["rank"] as? Number)?.toInt() ?: 0,
                        productId = (map["productId"] as? Number)?.toInt() ?: 0,
                        productName = (map["productName"] as? String) ?: "Unknown",
                        totalQuantity = (map["totalQuantity"] as? Number)?.toInt() ?: 0,
                        totalSales = (map["totalSales"] as? Number)?.toDouble() ?: 0.0,
                        image = map["image"] as? String
                    )
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Failed to fetch top products"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // HOTELS CRUD
    // ==========================================
    suspend fun getAllHotels(): Result<List<AdminHotelItem>> {
        return try {
            val response = apiService.getAllAdminHotels()
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.map { map ->
                    AdminHotelItem(
                        id = (map["id"] as? Number)?.toInt() ?: 0,
                        name = (map["name"] as? String) ?: "",
                        address = map["address"] as? String,
                        phone = map["phone"] as? String,
                        imageUrl = map["imageUrl"] as? String,
                        description = map["description"] as? String,
                        status = (map["status"] as? Number)?.toInt() ?: 1
                    )
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Failed to fetch hotels"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveHotel(id: Int?, name: String, address: String?, phone: String?, description: String?, status: Int): Result<Boolean> {
        return try {
            val payload = mapOf(
                "name" to name,
                "address" to (address ?: ""),
                "phone" to (phone ?: ""),
                "description" to (description ?: ""),
                "status" to status
            )
            val response = if (id != null && id > 0) {
                apiService.updateAdminHotel(id, payload)
            } else {
                apiService.createAdminHotel(payload)
            }
            if (response.isSuccessful) Result.success(true)
            else Result.failure(Exception("Failed to save hotel: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteHotel(id: Int): Result<Boolean> {
        return try {
            val response = apiService.deleteAdminHotel(id)
            if (response.isSuccessful) Result.success(true)
            else Result.failure(Exception("Failed to delete hotel: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // STAFF CRUD
    // ==========================================
    suspend fun getAllStaff(): Result<List<AdminStaffItem>> {
        return try {
            val response = apiService.getAllAdminStaff()
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.map { map ->
                    AdminStaffItem(
                        id = (map["id"] as? Number)?.toInt() ?: 0,
                        name = (map["name"] as? String) ?: "",
                        username = map["username"] as? String,
                        email = (map["email"] as? String) ?: "",
                        numberPhone = map["numberPhone"] as? String,
                        status = (map["status"] as? Number)?.toInt() ?: 1,
                        roleid = (map["roleid"] as? Number)?.toInt() ?: 2,
                        roleName = (map["roleName"] as? String) ?: "staff",
                        createdAt = map["createdAt"] as? String,
                        avatar = map["avatar"] as? String
                    )
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Failed to fetch staff"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createStaff(name: String, email: String, phone: String?, password: String?): Result<Boolean> {
        return try {
            val payload = mutableMapOf<String, Any>(
                "name" to name,
                "email" to email,
                "numberPhone" to (phone ?: ""),
                "status" to 1
            )
            if (!password.isNullOrBlank()) payload["password"] = password
            val response = apiService.createAdminStaff(payload)
            if (response.isSuccessful) Result.success(true)
            else Result.failure(Exception("Failed to create staff: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateStaff(id: Int, name: String, phone: String?, status: Int, password: String?): Result<Boolean> {
        return try {
            val payload = mutableMapOf<String, Any>(
                "name" to name,
                "numberPhone" to (phone ?: ""),
                "status" to status
            )
            if (!password.isNullOrBlank()) payload["password"] = password
            val response = apiService.updateAdminStaff(id, payload)
            if (response.isSuccessful) Result.success(true)
            else Result.failure(Exception("Failed to update staff: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteStaff(id: Int): Result<Boolean> {
        return try {
            val response = apiService.deleteAdminStaff(id)
            if (response.isSuccessful) Result.success(true)
            else Result.failure(Exception("Failed to delete staff: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // USERS CRUD
    // ==========================================
    suspend fun getAllUsers(): Result<List<AdminUserItem>> {
        return try {
            val response = apiService.getAllAdminUsers()
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.map { map ->
                    AdminUserItem(
                        id = (map["id"] as? Number)?.toInt() ?: 0,
                        name = (map["name"] as? String) ?: "",
                        username = map["username"] as? String,
                        email = (map["email"] as? String) ?: "",
                        numberPhone = map["numberPhone"] as? String,
                        status = (map["status"] as? Number)?.toInt() ?: 1,
                        roleid = (map["roleid"] as? Number)?.toInt() ?: 3,
                        roleName = (map["roleName"] as? String) ?: "user",
                        createdAt = map["createdAt"] as? String,
                        avatar = map["avatar"] as? String
                    )
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Failed to fetch users"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUser(id: Int, name: String, phone: String?, status: Int, password: String?): Result<Boolean> {
        return try {
            val payload = mutableMapOf<String, Any>(
                "name" to name,
                "numberPhone" to (phone ?: ""),
                "status" to status
            )
            if (!password.isNullOrBlank()) payload["password"] = password
            val response = apiService.updateAdminUser(id, payload)
            if (response.isSuccessful) Result.success(true)
            else Result.failure(Exception("Failed to update user: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteUser(id: Int): Result<Boolean> {
        return try {
            val response = apiService.deleteAdminUser(id)
            if (response.isSuccessful) Result.success(true)
            else Result.failure(Exception("Failed to delete user: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // BLOGS CRUD
    // ==========================================
    suspend fun getAllBlogs(): Result<List<AdminBlogItem>> {
        return try {
            val response = apiService.getAllAdminBlogs()
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.map { map ->
                    AdminBlogItem(
                        id = (map["id"] as? Number)?.toInt() ?: 0,
                        title = (map["title"] as? String) ?: "",
                        description = map["description"] as? String,
                        content = map["content"] as? String,
                        image = map["image"] as? String,
                        categoryId = (map["categoryId"] as? Number)?.toInt() ?: (map["category_id"] as? Number)?.toInt(),
                        status = (map["status"] as? Number)?.toInt() ?: 1,
                        author = (map["author"] as? String) ?: "Admin",
                        createdAt = map["createdAt"] as? String,
                        updatedAt = map["updatedAt"] as? String
                    )
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Failed to fetch blogs"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadBlogImage(file: java.io.File): Result<String> {
        return try {
            val fileBody = okhttp3.RequestBody.create("image/*".okhttpMediaType(), file)
            val part = okhttp3.MultipartBody.Part.createFormData("image", file.name, fileBody)
            val response = apiService.uploadBlogImage(part)
            if (response.isSuccessful && response.body() != null) {
                val map = response.body()!!
                val url = (map["imageUrl"] ?: map["image"]) as? String ?: ""
                Result.success(url)
            } else {
                Result.failure(Exception("Failed to upload blog image: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveBlog(id: Int?, title: String, description: String?, content: String?, status: Int, author: String?, image: String? = null): Result<Boolean> {
        return try {
            val payload = mutableMapOf<String, Any>(
                "title" to title,
                "description" to (description ?: ""),
                "content" to (content ?: ""),
                "status" to status,
                "author" to (author ?: "Admin")
            )
            if (!image.isNullOrBlank()) {
                payload["image"] = image
            }
            val response = if (id != null && id > 0) {
                apiService.updateAdminBlog(id, payload)
            } else {
                apiService.createAdminBlog(payload)
            }
            if (response.isSuccessful) Result.success(true)
            else Result.failure(Exception("Failed to save blog: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteBlog(id: Int): Result<Boolean> {
        return try {
            val response = apiService.deleteAdminBlog(id)
            if (response.isSuccessful) Result.success(true)
            else Result.failure(Exception("Failed to delete blog: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // PRODUCTS CRUD
    // ==========================================
    suspend fun getAllProducts(): Result<List<AdminProductItem>> {
        return try {
            val response = apiService.getAllAdminProducts()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to fetch products: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getProductCategories(): Result<List<AdminCategoryItem>> {
        return try {
            val response = apiService.getAdminProductCategories()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to fetch categories: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
        id: Int?,
        name: String,
        description: String,
        price: Double,
        quantity: Int,
        categoryId: Int,
        status: Int,
        imageFiles: List<java.io.File>? = null,
        existingImageUrls: List<String>? = null
    ): Result<AdminProductItem> {
        return try {
            val plainType = "text/plain".okhttpMediaType()
            val nameBody = okhttp3.RequestBody.create(plainType, name)
            val descBody = okhttp3.RequestBody.create(plainType, description)
            val priceBody = okhttp3.RequestBody.create(plainType, price.toString())
            val qtyBody = okhttp3.RequestBody.create(plainType, quantity.toString())
            val catBody = okhttp3.RequestBody.create(plainType, categoryId.toString())
            val statusBody = okhttp3.RequestBody.create(plainType, status.toString())

            val imageParts = imageFiles?.map { file ->
                val fileBody = okhttp3.RequestBody.create("image/*".okhttpMediaType(), file)
                okhttp3.MultipartBody.Part.createFormData("images", file.name, fileBody)
            }

            val urlParts = existingImageUrls?.map { url ->
                okhttp3.MultipartBody.Part.createFormData("imageUrls", url)
            }

            val response = if (id != null && id > 0) {
                apiService.updateAdminProduct(
                    id = id,
                    name = nameBody,
                    description = descBody,
                    price = priceBody,
                    quantity = qtyBody,
                    categoryId = catBody,
                    status = statusBody,
                    images = imageParts,
                    imageUrls = urlParts
                )
            } else {
                apiService.createAdminProduct(
                    name = nameBody,
                    description = descBody,
                    price = priceBody,
                    quantity = qtyBody,
                    categoryId = catBody,
                    status = statusBody,
                    images = imageParts,
                    imageUrls = urlParts
                )
            }

            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to save product: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
        id: Int?,
        name: String,
        description: String,
        price: Double,
        quantity: Int,
        categoryId: Int,
        status: Int,
        imageFile: java.io.File?
    ): Result<AdminProductItem> = saveProduct(
        id = id,
        name = name,
        description = description,
        price = price,
        quantity = quantity,
        categoryId = categoryId,
        status = status,
        imageFiles = if (imageFile != null) listOf(imageFile) else null
    )

    suspend fun deleteProduct(id: Int): Result<Unit> {
        return try {
            val response = apiService.deleteAdminProduct(id)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to delete product: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // CATEGORIES CRUD
    // ==========================================
    suspend fun getAllCategories(): Result<List<AdminCategoryItem>> {
        return try {
            val response = apiService.getAllCategories()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to fetch categories: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveCategory(id: Int?, name: String, description: String?): Result<Boolean> {
        return try {
            val payload = mapOf(
                "name" to name.trim(),
                "description" to (description?.trim() ?: "")
            )
            val response = if (id != null && id > 0) {
                apiService.updateCategory(id, payload)
            } else {
                apiService.createCategory(payload)
            }
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                val errorMsg = try {
                    val errJson = response.errorBody()?.string()
                    val obj = org.json.JSONObject(errJson ?: "")
                    obj.optString("message", "Failed to save category: ${response.code()}")
                } catch (ignored: Exception) {
                    "Failed to save category: ${response.code()}"
                }
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(id: Int): Result<String> {
        return try {
            val response = apiService.deleteCategory(id)
            if (response.isSuccessful) {
                val successMsg = try {
                    val bodyStr = response.body()?.string()
                    if (!bodyStr.isNullOrBlank()) {
                        val obj = org.json.JSONObject(bodyStr)
                        obj.optString("message", "Category deleted successfully")
                    } else "Category deleted successfully"
                } catch (ignored: Exception) {
                    "Category deleted successfully"
                }
                Result.success(successMsg)
            } else {
                val errorMsg = try {
                    val errJson = response.errorBody()?.string()
                    val obj = org.json.JSONObject(errJson ?: "")
                    obj.optString("message", "Failed to delete category: ${response.code()}")
                } catch (ignored: Exception) {
                    "Failed to delete category: ${response.code()}"
                }
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun String.okhttpMediaType() = this.toMediaTypeOrNull()
}
