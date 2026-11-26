package com.example.dacs3.network

import android.content.Context
import android.util.Log
import com.example.dacs3.BuildConfig
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.api.ApiService
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private val BASE_URL = BuildConfig.API_BASE_URL

    @Volatile
    private var apiService: ApiService? = null

    private val lock = Any()
    private val refreshClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun getInstance(context: Context): ApiService {
        return apiService ?: synchronized(this) {
            apiService ?: buildApiService(context.applicationContext).also { apiService = it }
        }
    }

    private fun buildApiService(appContext: Context): ApiService {
        val tokenManager = TokenManager(appContext)

        val authInterceptor = Interceptor { chain ->
            var request = chain.request()
            val path = request.url.encodedPath
            val isAuthEndpoint = path.endsWith("/auth/login") ||
                path.endsWith("/auth/register") ||
                path.endsWith("/auth/refresh")

            val token = tokenManager.getAccessToken()
            if (!isAuthEndpoint && token != null) {
                request = request.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            }

            var response = chain.proceed(request)

            if (!isAuthEndpoint && (response.code == 401 || response.code == 403)) {
                if (BuildConfig.DEBUG) {
                    Log.d("RetrofitClient", "Received ${response.code}; attempting silent token refresh")
                }

                synchronized(lock) {
                    val currentToken = tokenManager.getAccessToken()
                    if (currentToken != null && currentToken != token) {
                        val newRequest = chain.request().newBuilder()
                            .header("Authorization", "Bearer $currentToken")
                            .build()
                        response.close()
                        return@Interceptor chain.proceed(newRequest)
                    }

                    val refreshToken = tokenManager.getRefreshToken()
                    if (!refreshToken.isNullOrEmpty()) {
                        val newToken = refreshAccessTokenSync(refreshToken)

                        if (newToken != null) {
                            tokenManager.saveTokens(newToken, refreshToken)
                            val newRequest = chain.request().newBuilder()
                                .header("Authorization", "Bearer $newToken")
                                .build()
                            response.close()
                            response = chain.proceed(newRequest)
                        } else if (response.code == 401) {
                            tokenManager.clearTokens()
                        }
                    } else if (response.code == 401) {
                        tokenManager.clearTokens()
                    }
                }
            }
            response
        }

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(ApiService::class.java)
    }

    private fun refreshAccessTokenSync(refreshToken: String): String? {
        return try {
            val json = JSONObject().apply { put("refreshToken", refreshToken) }
            val body = json.toString().toRequestBody("application/json".toMediaTypeOrNull())

            val request = Request.Builder()
                .url("${BASE_URL}auth/refresh")
                .post(body)
                .build()

            refreshClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val responseString = response.body?.string()
                    if (responseString != null) {
                        val jsonObject = JSONObject(responseString)
                        if (jsonObject.optBoolean("success", false)) {
                            val newToken = jsonObject.optString("accessToken", jsonObject.optString("token"))
                            if (newToken.isNotEmpty()) {
                                return newToken
                            }
                        }
                    }
                }
                null
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e("RetrofitClient", "Token refresh error: ${e.message}")
            }
            null
        }
    }
}
