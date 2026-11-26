package com.example.dacs3.ui.staff

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.databinding.ActivityStaffOrderDetailBinding
import com.example.dacs3.model.OrderDTO
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.StaffRepository
import com.example.dacs3.ui.order.OrderDetailAdapter
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.util.UiState
import com.example.dacs3.viewmodel.StaffOrderDetailViewModel
import com.example.dacs3.viewmodel.StaffOrderDetailViewModelFactory

class StaffOrderDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStaffOrderDetailBinding
    private lateinit var viewModel: StaffOrderDetailViewModel
    private var orderId: Int = -1

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStaffOrderDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val apiService = RetrofitClient.getInstance(this)
        val repository = StaffRepository(apiService)
        val factory = StaffOrderDetailViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[StaffOrderDetailViewModel::class.java]

        setSupportActionBar(binding.toolbarStaffDetail)
        binding.toolbarStaffDetail.setNavigationOnClickListener { finish() }

        orderId = intent.getIntExtra("ORDER_ID", -1)
        if (orderId == -1) {
            Toast.makeText(this, "Invalid order", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupButtons()
        observeViewModel()

        viewModel.loadOrderDetail(orderId)
    }

    private fun setupButtons() {
        binding.btnClaimOrder.setOnClickListener {
            viewModel.claimOrder(orderId)
        }

        binding.btnStatusDelivering.setOnClickListener {
            viewModel.updateStatus(orderId, "delivering")
        }

        binding.btnStatusDelivered.setOnClickListener {
            viewModel.updateStatus(orderId, "delivered_to_reception")
        }

        binding.btnStatusCompleted.setOnClickListener {
            viewModel.updateStatus(orderId, "completed")
        }
    }

    private fun observeViewModel() {
        viewModel.orderDetailState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    // Could show progress
                }
                is UiState.Success -> {
                    bindOrderDetail(state.data)
                }
                is UiState.Error -> {
                    Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
                }
                UiState.Idle -> {}
            }
        }

        viewModel.actionState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.btnClaimOrder.isEnabled = false
                }
                is UiState.Success -> {
                    binding.btnClaimOrder.isEnabled = true
                    Toast.makeText(this, state.data, Toast.LENGTH_SHORT).show()
                }
                is UiState.Error -> {
                    binding.btnClaimOrder.isEnabled = true
                    Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
                }
                UiState.Idle -> {}
            }
        }
    }

    private fun bindOrderDetail(order: OrderDTO) {
        binding.tvStaffOrderId.text = "Order #${order.id}"
        binding.tvStaffOrderDate.text = "Date: ${order.orderDate ?: "N/A"}"
        binding.tvStaffHotelName.text = "Hotel: ${order.hotelName ?: "N/A"}"
        binding.tvStaffRoomNumber.text = "Room: ${order.roomNumber ?: "N/A"}"
        binding.tvStaffGuestName.text = "Guest: ${order.guestName ?: "N/A"}"
        binding.tvStaffGuestPhone.text = "Phone: ${order.guestPhone ?: "N/A"}"
        binding.tvStaffOrderAddress.text = "Address: ${order.addressDetail ?: "N/A"}"
        binding.tvStaffOrderTotal.text = "Total: ${String.format("%,.0f", order.totalPrice)}đ"
        binding.tvStaffOrderStatus.text = "Order Status: ${order.deliveryStatusStr ?: "Pending"}"
        binding.tvStaffPaymentStatus.text = "Payment Status: ${order.paymentStatus ?: "Unpaid"}"
        binding.tvStaffAssignedStaff.text = "Assigned Staff: ${order.staffName ?: "Unassigned"}"

        if (!order.items.isNullOrEmpty()) {
            binding.rvStaffOrderItems.layoutManager = LinearLayoutManager(this)
            binding.rvStaffOrderItems.adapter = OrderDetailAdapter(
                order.items,
                order.deliveryStatusStr ?: ""
            ) { _, _ -> }
        }

        updateButtonVisibility(order.deliveryStatusStr)
    }

    private fun updateButtonVisibility(deliveryStatus: String?) {
        when (deliveryStatus?.lowercase()) {
            "pending", "confirmed", "new" -> {
                binding.btnClaimOrder.visibility = View.VISIBLE
                binding.btnStatusDelivering.visibility = View.GONE
                binding.btnStatusDelivered.visibility = View.GONE
                binding.btnStatusCompleted.visibility = View.GONE
            }
            "preparing" -> {
                binding.btnClaimOrder.visibility = View.GONE
                binding.btnStatusDelivering.visibility = View.VISIBLE
                binding.btnStatusDelivered.visibility = View.GONE
                binding.btnStatusCompleted.visibility = View.GONE
            }
            "delivering" -> {
                binding.btnClaimOrder.visibility = View.GONE
                binding.btnStatusDelivering.visibility = View.GONE
                binding.btnStatusDelivered.visibility = View.VISIBLE
                binding.btnStatusCompleted.visibility = View.GONE
            }
            "delivered_to_reception" -> {
                binding.btnClaimOrder.visibility = View.GONE
                binding.btnStatusDelivering.visibility = View.GONE
                binding.btnStatusDelivered.visibility = View.GONE
                binding.btnStatusCompleted.visibility = View.VISIBLE
            }
            else -> {
                binding.btnClaimOrder.visibility = View.GONE
                binding.btnStatusDelivering.visibility = View.GONE
                binding.btnStatusDelivered.visibility = View.GONE
                binding.btnStatusCompleted.visibility = View.GONE
            }
        }
    }
}
