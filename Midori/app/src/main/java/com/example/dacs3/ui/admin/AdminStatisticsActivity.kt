package com.example.dacs3.ui.admin

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.adapter.AdminStatisticsAdapter
import com.example.dacs3.adapter.AdminTopProductsAdapter
import com.example.dacs3.databinding.ActivityAdminStatisticsBinding
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.AdminRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.viewmodel.AdminStatisticsViewModel
import com.example.dacs3.viewmodel.AdminStatisticsViewModelFactory
import java.text.NumberFormat
import java.util.Locale

class AdminStatisticsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminStatisticsBinding
    private lateinit var viewModel: AdminStatisticsViewModel
    private val revenueAdapter = AdminStatisticsAdapter()
    private val topProductsAdapter = AdminTopProductsAdapter()
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))

    private var selectedPeriod: String = "daily"

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminStatisticsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarStatistics.setNavigationOnClickListener {
            finish()
        }

        val apiService = RetrofitClient.getInstance(this)
        val repository = AdminRepository(apiService)
        val factory = AdminStatisticsViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[AdminStatisticsViewModel::class.java]

        setupRecyclerViews()
        setupPeriodButtons()
        observeViewModel()

        viewModel.setPeriod(selectedPeriod)
    }

    private fun setupRecyclerViews() {
        binding.rvRevenueBreakdown.apply {
            layoutManager = LinearLayoutManager(this@AdminStatisticsActivity)
            adapter = revenueAdapter
        }

        binding.rvTopProducts.apply {
            layoutManager = LinearLayoutManager(this@AdminStatisticsActivity)
            adapter = topProductsAdapter
        }
    }

    private fun setupPeriodButtons() {
        val buttons = mapOf(
            binding.btnPeriodHourly to "hourly",
            binding.btnPeriodDaily to "daily",
            binding.btnPeriodMonthly to "monthly",
            binding.btnPeriodYearly to "yearly"
        )

        buttons.forEach { (button, period) ->
            button.setOnClickListener {
                selectedPeriod = period
                updateButtonStyles()
                viewModel.setPeriod(period)
            }
        }

        updateButtonStyles()
    }

    private fun updateButtonStyles() {
        val buttonMap = listOf(
            binding.btnPeriodHourly to "hourly",
            binding.btnPeriodDaily to "daily",
            binding.btnPeriodMonthly to "monthly",
            binding.btnPeriodYearly to "yearly"
        )

        buttonMap.forEach { (button, period) ->
            if (period == selectedPeriod) {
                button.setBackgroundColor(Color.parseColor("#0F172A"))
                button.setTextColor(Color.WHITE)
            } else {
                button.setBackgroundColor(Color.TRANSPARENT)
                button.setTextColor(Color.parseColor("#64748B"))
            }
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(this) { loading ->
            binding.pbLoadingRevenue.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.revenueList.observe(this) { list ->
            revenueAdapter.submitList(list)
            binding.tvNoRevenueData.visibility = if (list.isNullOrEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.topProducts.observe(this) { list ->
            topProductsAdapter.submitList(list)
        }

        viewModel.totalRevenue.observe(this) { total ->
            binding.tvPeriodRevenueTotal.text = currencyFormat.format(total)
        }

        viewModel.totalOrders.observe(this) { count ->
            binding.tvPeriodOrdersTotal.text = "$count total paid orders in this period"
        }

        viewModel.errorMessage.observe(this) { err ->
            if (!err.isNullOrBlank()) {
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
