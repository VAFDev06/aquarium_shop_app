package com.example.dacs3.ui.admin

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.databinding.ActivityAdminDashboardBinding
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.network.SocketManager
import com.example.dacs3.repository.AdminRepository
import com.example.dacs3.ui.auth.LoginActivity
import com.example.dacs3.ui.staff.StaffOrderListActivity
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.viewmodel.AdminDashboardViewModel
import com.example.dacs3.viewmodel.AdminDashboardViewModelFactory
import java.text.NumberFormat
import java.util.Locale

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding
    private lateinit var tokenManager: TokenManager
    private lateinit var viewModel: AdminDashboardViewModel
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tokenManager = TokenManager(this)

        val apiService = RetrofitClient.getInstance(this)
        val repository = AdminRepository(apiService)
        val factory = AdminDashboardViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[AdminDashboardViewModel::class.java]

        setupListeners()
        observeViewModel()

        window.statusBarColor = android.graphics.Color.parseColor("#F8FAFC")
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadOverview()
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

        binding.btnAdminLogoutBottom.setOnClickListener { logoutAction() }

        binding.btnOpenStatistics.setOnClickListener {
            startActivity(Intent(this, AdminStatisticsActivity::class.java))
        }

        binding.cardManageHotels.setOnClickListener {
            startActivity(Intent(this, AdminHotelManagementActivity::class.java))
        }

        binding.cardManageStaff.setOnClickListener {
            startActivity(Intent(this, AdminStaffManagementActivity::class.java))
        }

        binding.cardManageUsers.setOnClickListener {
            startActivity(Intent(this, AdminUserManagementActivity::class.java))
        }

        binding.cardManageBlogs.setOnClickListener {
            startActivity(Intent(this, AdminBlogManagementActivity::class.java))
        }

        binding.cardManageOrders.setOnClickListener {
            startActivity(Intent(this, StaffOrderListActivity::class.java).apply {
                putExtra("EXTRA_STATUS", "all")
            })
        }

        binding.cardManageProducts.setOnClickListener {
            startActivity(Intent(this, AdminProductManagementActivity::class.java))
        }

        binding.cardManageCategories.setOnClickListener {
            startActivity(Intent(this, AdminCategoryManagementActivity::class.java))
        }

        binding.cardManageChat.setOnClickListener {
            startActivity(Intent(this, AdminConversationListActivity::class.java))
        }
    }

    private fun observeViewModel() {
        viewModel.overview.observe(this) { data ->
            binding.tvOverviewRevenue.text = currencyFormat.format(data.totalRevenue)
            binding.tvOverviewOrders.text = data.totalOrders.toString()
            binding.tvOverviewCompletedOrders.text = "${data.completedOrders} completed"
            binding.tvOverviewUsers.text = data.customerCount.toString()
            binding.tvOverviewStaff.text = data.staffCount.toString()
            binding.tvOverviewHotels.text = data.hotelCount.toString()
        }

        viewModel.errorMessage.observe(this) { err ->
            if (!err.isNullOrBlank()) {
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
