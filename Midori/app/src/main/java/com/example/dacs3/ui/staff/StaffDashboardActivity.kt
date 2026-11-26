package com.example.dacs3.ui.staff

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.dacs3.R
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.databinding.ActivityStaffDashboardBinding
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.network.SocketManager
import com.example.dacs3.repository.StaffRepository
import com.example.dacs3.ui.auth.LoginActivity
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.util.UiState
import com.example.dacs3.viewmodel.StaffDashboardViewModel
import com.example.dacs3.viewmodel.StaffDashboardViewModelFactory

class StaffDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStaffDashboardBinding
    private lateinit var tokenManager: TokenManager
    private lateinit var viewModel: StaffDashboardViewModel

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStaffDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tokenManager = TokenManager(this)

        val apiService = RetrofitClient.getInstance(this)
        val repository = StaffRepository(apiService)
        val factory = StaffDashboardViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[StaffDashboardViewModel::class.java]

        val staffName = tokenManager.getUserName()
        if (staffName.isNotEmpty()) {
            binding.tvStaffGreeting.text = getString(R.string.greeting_staff, staffName)
        } else {
            binding.tvStaffGreeting.text = getString(R.string.greeting_staff, "Staff")
        }

        setupListeners()
        observeViewModel()

        window.statusBarColor = android.graphics.Color.parseColor("#F8FAFC")
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadMetrics()
    }

    private fun setupListeners() {
        val logoutAction = {
            SocketManager.disconnect()
            tokenManager.clearTokens()
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }

        binding.btnStaffLogoutAction.setOnClickListener { logoutAction() }

        // Metric cards click -> open order list with pre-selected tab
        binding.cardNewOrders.setOnClickListener {
            openOrderList("confirmed")
        }
        binding.cardPreparingOrders.setOnClickListener {
            openOrderList("preparing")
        }
        binding.cardDeliveringOrders.setOnClickListener {
            openOrderList("delivering")
        }
        binding.cardCompletedOrders.setOnClickListener {
            openOrderList("completed")
        }

        // Action buttons
        binding.btnAllOrders.setOnClickListener {
            openOrderList("all")
        }
        binding.btnMyOrders.setOnClickListener {
            openOrderList("my_orders")
        }
        binding.btnStaffMessages.setOnClickListener {
            startActivity(Intent(this, com.example.dacs3.ui.admin.AdminConversationListActivity::class.java))
        }
        binding.btnStaffProducts.setOnClickListener {
            startActivity(Intent(this, com.example.dacs3.ui.admin.AdminProductManagementActivity::class.java))
        }
    }

    private fun openOrderList(status: String) {
        val intent = Intent(this, StaffOrderListActivity::class.java).apply {
            putExtra("EXTRA_STATUS", status)
        }
        startActivity(intent)
    }

    private fun observeViewModel() {
        viewModel.metricsState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.pbStaffDashboard.visibility = View.VISIBLE
                }
                is UiState.Success -> {
                    binding.pbStaffDashboard.visibility = View.GONE
                    val data = state.data
                    binding.tvCountNewOrders.text = data.newOrders.toString()
                    binding.tvCountPreparingOrders.text = data.preparingOrders.toString()
                    binding.tvCountDeliveringOrders.text = data.deliveringOrders.toString()
                    binding.tvCountCompletedOrders.text = data.completedOrders.toString()
                }
                is UiState.Error -> {
                    binding.pbStaffDashboard.visibility = View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
                }
                UiState.Idle -> {}
            }
        }
    }
}
