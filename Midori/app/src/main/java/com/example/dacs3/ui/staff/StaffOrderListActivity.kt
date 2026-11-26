package com.example.dacs3.ui.staff

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.R
import com.example.dacs3.adapter.StaffOrderAdapter
import com.example.dacs3.databinding.ActivityStaffOrderListBinding
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.StaffRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.util.UiState
import com.example.dacs3.viewmodel.StaffOrderViewModel
import com.example.dacs3.viewmodel.StaffOrderViewModelFactory

class StaffOrderListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStaffOrderListBinding
    private lateinit var viewModel: StaffOrderViewModel
    private var currentStatus = "confirmed"

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStaffOrderListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val apiService = RetrofitClient.getInstance(this)
        val repository = StaffRepository(apiService)
        val factory = StaffOrderViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[StaffOrderViewModel::class.java]

        setSupportActionBar(binding.toolbarStaff)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarStaff.setNavigationOnClickListener { finish() }

        binding.rvStaffOrders.layoutManager = LinearLayoutManager(this)

        val initialStatus = intent.getStringExtra("EXTRA_STATUS")
        if (!initialStatus.isNullOrEmpty()) {
            currentStatus = initialStatus
        }

        setupTabButtons()
        updateTabButtonUI()
        observeViewModel()

        viewModel.loadOrders(currentStatus)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun setupTabButtons() {
        binding.btnTabAll.setOnClickListener {
            currentStatus = "all"
            updateTabButtonUI()
            viewModel.loadOrders(currentStatus)
        }
        binding.btnTabConfirmed.setOnClickListener {
            currentStatus = "confirmed"
            updateTabButtonUI()
            viewModel.loadOrders(currentStatus)
        }
        binding.btnTabPreparing.setOnClickListener {
            currentStatus = "preparing"
            updateTabButtonUI()
            viewModel.loadOrders(currentStatus)
        }
        binding.btnTabDelivering.setOnClickListener {
            currentStatus = "delivering"
            updateTabButtonUI()
            viewModel.loadOrders(currentStatus)
        }
        binding.btnTabCompleted.setOnClickListener {
            currentStatus = "completed"
            updateTabButtonUI()
            viewModel.loadOrders(currentStatus)
        }
        binding.btnTabMyOrders.setOnClickListener {
            currentStatus = "my_orders"
            updateTabButtonUI()
            viewModel.loadOrders(currentStatus)
        }
    }

    private fun updateTabButtonUI() {
        val buttons = mapOf(
            "all" to binding.btnTabAll,
            "confirmed" to binding.btnTabConfirmed,
            "preparing" to binding.btnTabPreparing,
            "delivering" to binding.btnTabDelivering,
            "completed" to binding.btnTabCompleted,
            "my_orders" to binding.btnTabMyOrders
        )

        buttons.forEach { (status, button) ->
            if (status == currentStatus) {
                button.setBackgroundColor(Color.parseColor("#0F172A"))
                button.setTextColor(Color.WHITE)
            } else {
                button.setBackgroundColor(Color.TRANSPARENT)
                button.setTextColor(Color.parseColor("#64748B"))
            }
        }
    }

    private fun observeViewModel() {
        viewModel.ordersState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.progressBarStaff.visibility = View.VISIBLE
                    binding.rvStaffOrders.visibility = View.GONE
                    binding.tvEmptyStaff.visibility = View.GONE
                }
                is UiState.Success -> {
                    binding.progressBarStaff.visibility = View.GONE
                    val orders = state.data
                    if (orders.isEmpty()) {
                        binding.tvEmptyStaff.text = getString(R.string.msg_no_orders)
                        binding.tvEmptyStaff.visibility = View.VISIBLE
                        binding.rvStaffOrders.visibility = View.GONE
                    } else {
                        binding.tvEmptyStaff.visibility = View.GONE
                        val adapter = StaffOrderAdapter(orders) { orderId ->
                            val intent = Intent(this@StaffOrderListActivity, StaffOrderDetailActivity::class.java).apply {
                                putExtra("ORDER_ID", orderId)
                            }
                            startActivity(intent)
                        }
                        binding.rvStaffOrders.adapter = adapter
                        binding.rvStaffOrders.visibility = View.VISIBLE
                    }
                }
                is UiState.Error -> {
                    binding.progressBarStaff.visibility = View.GONE
                    binding.tvEmptyStaff.text = state.message
                    binding.tvEmptyStaff.visibility = View.VISIBLE
                    binding.rvStaffOrders.visibility = View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
                }
                UiState.Idle -> {}
            }
        }
    }
}
