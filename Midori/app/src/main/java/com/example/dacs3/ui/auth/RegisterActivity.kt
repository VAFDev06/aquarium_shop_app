package com.example.dacs3.ui.auth

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.dacs3.databinding.ActivityRegisterBinding
import com.example.dacs3.model.RegisterRequest
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.Token.TokenManager
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tokenManager = TokenManager(this)
        tokenManager.clearTokens()

        binding.txtGoToLogin.setOnClickListener {
            finish()
        }

        binding.btnRegister.setOnClickListener {
            val email = binding.edtRegEmail.text.toString().trim()
            val password = binding.edtRegPassword.text.toString().trim()
            val confirmPass = binding.edtConfirmPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please enter all information",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (!email.endsWith("@gmail.com")) {
                Toast.makeText(
                    this,
                    "Email must end with @gmail.com",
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

            if (password != confirmPass) {
                Toast.makeText(
                    this,
                    "Passwords do not match!",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            performRegister(email, password)
        }
    }

    private fun performRegister(email: String, pass: String) {
        lifecycleScope.launch {
            try {

                val request = RegisterRequest(email, pass)
                val response =
                    RetrofitClient.getInstance(this@RegisterActivity)
                        .register(request)

                if (response.isSuccessful && response.body() != null) {
                    val authResponse = response.body()!!

                    if (authResponse.success) {
                        Toast.makeText(
                            this@RegisterActivity,
                            "Registration successful! Please log in.",
                            Toast.LENGTH_LONG
                        ).show()

                        finish() // Return to login screen

                    } else {
                        Toast.makeText(
                            this@RegisterActivity,
                            authResponse.message,
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } else {
                    Toast.makeText(
                        this@RegisterActivity,
                        "Server connection error",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@RegisterActivity,
                    "Network error: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}