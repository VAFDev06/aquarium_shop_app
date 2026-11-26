package com.example.dacs3.ui.auth

import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.Token.TokenManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.dacs3.databinding.ActivityLoginBinding
import com.example.dacs3.model.LoginRequest
import com.example.dacs3.ui.home.HomeActivity

import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tokenManager = TokenManager(this)
        tokenManager.clearTokens()

        binding.txtGoToRegister.setOnClickListener {

            val intent = Intent(this, RegisterActivity::class.java)

            startActivity(intent)
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.edtEmail.text.toString().trim()
            val password = binding.edtPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please enter all information",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(
                    this,
                    "Please enter a valid email address",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (password.length < 6) {
                Toast.makeText(
                    this,
                    "Password must be at least 6 characters",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            performLogin(email, password)
        }
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.example.dacs3.util.LocaleHelper.applyLanguage(newBase))
    }

    private fun performLogin(email: String, pass: String) {
        lifecycleScope.launch {
            try {
                val request = LoginRequest(email, pass)
                val response =
                    RetrofitClient.getInstance(this@LoginActivity).login(request)

                if (response.isSuccessful && response.body() != null) {
                    val authResponse = response.body()!!

                    if (authResponse.success) {
                        Toast.makeText(
                            this@LoginActivity,
                            "Login successful!",
                            Toast.LENGTH_SHORT
                        ).show()

                        // --- SAVE TOKEN & ROLE ---
                        val token = authResponse.token
                        val refToken = authResponse.refreshToken
                        val role = authResponse.role ?: "user"
                        tokenManager.saveUserRole(role)

                        val userName = authResponse.user?.name
                        if (!userName.isNullOrEmpty()) {
                            tokenManager.saveUserName(userName)
                        }

                        if (token.isNullOrEmpty()) {
                            Toast.makeText(
                                this@LoginActivity,
                                "Login failed: missing authentication token",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@launch
                        }

                        tokenManager.saveTokens(
                            token,
                            refToken ?: ""
                        )

                        // SAVE USER ID
                        val userId = authResponse.user?.id
                        if (userId != null) {
                            tokenManager.saveUserId(userId)
                        }

                        val targetActivity = when (role.lowercase().trim()) {
                            "1", "admin", "role_admin" -> com.example.dacs3.ui.admin.AdminDashboardActivity::class.java
                            "2", "staff", "role_staff" -> com.example.dacs3.ui.staff.StaffDashboardActivity::class.java
                            else -> HomeActivity::class.java
                        }
                        val intent = Intent(this@LoginActivity, targetActivity)
                        startActivity(intent)
                        finish()

                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            authResponse.message,
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } else {
                    Toast.makeText(
                        this@LoginActivity,
                        "Server connection error",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@LoginActivity,
                    "Network error: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}