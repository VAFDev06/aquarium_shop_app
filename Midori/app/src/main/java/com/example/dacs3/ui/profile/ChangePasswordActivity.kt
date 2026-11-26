package com.example.dacs3.ui.profile

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.dacs3.R
import com.example.dacs3.network.RetrofitClient
import kotlinx.coroutines.launch

class ChangePasswordActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

        val toolbar = findViewById<Toolbar>(R.id.toolbarChangePass)
        toolbar.setNavigationOnClickListener { finish() }

        val edtOldPass = findViewById<EditText>(R.id.edtOldPassword)
        val edtNewPass = findViewById<EditText>(R.id.edtNewPassword)
        val edtConfirmPass = findViewById<EditText>(R.id.edtConfirmPassword)
        val btnSave = findViewById<Button>(R.id.btnSavePassword)

        btnSave.setOnClickListener {

            val oldPass = edtOldPass.text.toString().trim()
            val newPass = edtNewPass.text.toString().trim()
            val confirmPass = edtConfirmPass.text.toString().trim()

            // 1. Validate input
            if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please enter all information!",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (newPass.length < 6) {
                Toast.makeText(
                    this,
                    "New password must be at least 6 characters!",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (newPass != confirmPass) {
                Toast.makeText(
                    this,
                    "Confirm password does not match!",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            // 2. Prepare data to send to Server
            val requestBody = HashMap<String, String>()
            requestBody["oldPassword"] = oldPass
            requestBody["newPassword"] = newPass

            // 3. Get Token and Call API
            lifecycleScope.launch {
                try {

                    val prefs = getSharedPreferences(
                        "MyPrefs",
                        Context.MODE_PRIVATE
                    )

                    val token = prefs.getString("TOKEN", "") ?: ""
                    val authHeader = "Bearer $token"

                    val response =
                        RetrofitClient
                            .getInstance(this@ChangePasswordActivity)
                            .changePassword(
                                authHeader,
                                requestBody
                            )

                    if (response.isSuccessful) {

                        Toast.makeText(
                            this@ChangePasswordActivity,
                            "Password changed successfully!",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()

                    } else {

                        val errorMsg =
                            response.errorBody()?.string()
                                ?: "Failed to change password"

                        Toast.makeText(
                            this@ChangePasswordActivity,
                            errorMsg,
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } catch (e: Exception) {

                    Toast.makeText(
                        this@ChangePasswordActivity,
                        "Network error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}