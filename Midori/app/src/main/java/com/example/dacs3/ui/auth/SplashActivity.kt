package com.example.dacs3.ui.auth

import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.auth0.android.jwt.JWT
import com.example.dacs3.BuildConfig
import com.example.dacs3.databinding.ActivitySplashBinding
import com.example.dacs3.ui.home.HomeActivity
import com.example.dacs3.Token.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Date

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private lateinit var tokenManager: TokenManager
    private val splashHandler = Handler(Looper.getMainLooper())
    private var loadingAnimator: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tokenManager = TokenManager(this)

        binding.llMascot.scaleX = 0f
        binding.llMascot.scaleY = 0f

        binding.llMascot.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(1000)
            .setInterpolator(OvershootInterpolator(1.5f))
            .start()

        // Fun loading messages
        val funnyMessages = listOf(
            "Checking the shelves...",
            "Preparing your shopping cart...",
            "Finding the best deals...",
            "Almost ready, boss!"
        )

        var msgIndex = 0

        val textRunnable = object : Runnable {
            override fun run() {
                binding.tvLoadingText.text = funnyMessages[msgIndex]
                msgIndex++

                if (msgIndex < funnyMessages.size) {
                    splashHandler.postDelayed(this, 700)
                }
            }
        }

        splashHandler.postDelayed(textRunnable, 500)

        // Smooth loading bar animation to 100%
        val animator = ValueAnimator.ofInt(0, 100)
        loadingAnimator = animator

        animator.duration = 2800

        animator.addUpdateListener { animation ->
            binding.loadingBar.progress = animation.animatedValue as Int
        }

        animator.start()

        lifecycleScope.launch(Dispatchers.IO) {
            delay(4000)
            checkAndNavigate()
        }
    }

    private suspend fun checkAndNavigate() {
        val accessToken = tokenManager.getAccessToken()
        val refreshToken = tokenManager.getRefreshToken()

        if (accessToken.isNullOrEmpty() || refreshToken.isNullOrEmpty()) {
            goToLogin()
            return
        }

        if (isTokenExpiringSoon(accessToken)) {
            Log.d(
                "Splash",
                "Old token has expired! Requesting a new token..."
            )

            val isRefreshSuccess = refreshAccessTokenSync(refreshToken)

            if (isRefreshSuccess) {
                goToHome()
            } else {
                Log.e(
                    "Splash",
                    "Access token and refresh token are expired. Please log in again."
                )

                tokenManager.clearTokens()
                goToLogin()
            }

        } else {
            Log.d(
                "Splash",
                "Token is still valid! Welcome back..."
            )

            goToHome()
        }
    }

    override fun onDestroy() {
        splashHandler.removeCallbacksAndMessages(null)
        loadingAnimator?.cancel()
        super.onDestroy()
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.example.dacs3.util.LocaleHelper.applyLanguage(newBase))
    }

    private suspend fun goToHome() {
        withContext(Dispatchers.Main) {
            val role = tokenManager.getUserRole()?.lowercase()?.trim() ?: "user"
            val targetClass = when (role) {
                "1", "admin", "role_admin" -> com.example.dacs3.ui.admin.AdminDashboardActivity::class.java
                "2", "staff", "role_staff" -> com.example.dacs3.ui.staff.StaffDashboardActivity::class.java
                else -> HomeActivity::class.java
            }
            startActivity(
                Intent(
                    this@SplashActivity,
                    targetClass
                )
            )
            finish()
        }
    }

    private suspend fun goToLogin() {
        withContext(Dispatchers.Main) {
            startActivity(
                Intent(
                    this@SplashActivity,
                    LoginActivity::class.java
                )
            )
            finish()
        }
    }

    private fun isTokenExpiringSoon(token: String): Boolean {
        try {
            val jwt = JWT(token)
            val expiresAt: Date? = jwt.expiresAt

            if (expiresAt != null) {

                // Check if the token has more than 1 minute remaining
                val timeRemaining =
                    expiresAt.time - System.currentTimeMillis()

                return timeRemaining < 60000
            }

        } catch (e: Exception) {
            return true
        }

        return true
    }

    private fun refreshAccessTokenSync(refreshToken: String): Boolean {
        try {
            val client = OkHttpClient()

            val json = JSONObject().apply {
                put("refreshToken", refreshToken)
            }

            val body = json.toString()
                .toRequestBody(
                    "application/json".toMediaTypeOrNull()
                )

            val request = Request.Builder()
                .url("${BuildConfig.API_BASE_URL}auth/refresh")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val responseString = response.body?.string()
                    if (responseString != null) {
                        val jsonObject = JSONObject(responseString)
                        if (jsonObject.optBoolean("success", false)) {
                            val newToken = jsonObject.optString(
                                "accessToken",
                                jsonObject.optString("token")
                            )

                            val role = jsonObject.optString("role")
                            if (!role.isNullOrEmpty()) {
                                tokenManager.saveUserRole(role)
                            }

                            val userObj = jsonObject.optJSONObject("user")
                            if (userObj != null) {
                                val userName = userObj.optString("name")
                                if (!userName.isNullOrEmpty()) {
                                    tokenManager.saveUserName(userName)
                                }
                            }

                            if (newToken.isNotEmpty()) {
                                tokenManager.saveTokens(
                                    newToken,
                                    refreshToken
                                )
                                return true
                            }
                        }
                    }
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return false
    }
}