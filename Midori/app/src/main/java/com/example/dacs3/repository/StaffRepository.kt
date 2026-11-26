package com.example.dacs3.repository

import com.example.dacs3.api.ApiService
import com.example.dacs3.model.OrderDTO

class StaffRepository(private val apiService: ApiService) {

    suspend fun getDashboardMetrics(): Result<Map<String, Any>> {
        return try {
            val response = apiService.getStaffDashboardMetrics()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to load metrics: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOrdersByStatus(status: String): Result<List<OrderDTO>> {
        return try {
            val response = if (status == "my_orders") {
                apiService.getMyClaimedOrders()
            } else {
                apiService.getStaffOrders(status)
            }

            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to fetch orders: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOrderDetail(orderId: Int): Result<OrderDTO> {
        return try {
            val response = apiService.getStaffOrderDetail(orderId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to fetch order detail: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun claimOrder(orderId: Int): Result<Unit> {
        return try {
            val response = apiService.claimOrder(orderId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to claim order: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDeliveryStatus(orderId: Int, status: String): Result<Unit> {
        return try {
            val body = HashMap<String, String>()
            body["status"] = status
            val response = apiService.updateOrderDeliveryStatus(orderId, body)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to update status: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
