package com.example.dacs3.ui.admin

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.R
import com.example.dacs3.adapter.AdminHotelAdapter
import com.example.dacs3.databinding.ActivityAdminHotelManagementBinding
import com.example.dacs3.model.AdminHotelItem
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.AdminRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.viewmodel.AdminHotelViewModel
import com.example.dacs3.viewmodel.AdminHotelViewModelFactory

class AdminHotelManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminHotelManagementBinding
    private lateinit var viewModel: AdminHotelViewModel
    private lateinit var adapter: AdminHotelAdapter

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminHotelManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarHotelManagement.setNavigationOnClickListener {
            finish()
        }

        val apiService = RetrofitClient.getInstance(this)
        val repository = AdminRepository(apiService)
        val factory = AdminHotelViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[AdminHotelViewModel::class.java]

        setupRecyclerView()
        setupListeners()
        observeViewModel()

        viewModel.loadHotels()
    }

    private fun setupRecyclerView() {
        adapter = AdminHotelAdapter(
            onEdit = { hotel -> showAddEditDialog(hotel) },
            onToggleStatus = { hotel -> viewModel.toggleHotelStatus(hotel) },
            onDelete = { hotel -> confirmDelete(hotel) }
        )
        binding.rvHotels.layoutManager = LinearLayoutManager(this)
        binding.rvHotels.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnAddHotel.setOnClickListener {
            showAddEditDialog(null)
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(this) { loading ->
            binding.pbLoadingHotels.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.hotels.observe(this) { list ->
            adapter.submitList(list)
            binding.tvHotelCountLabel.text = "Partner Hotels (${list.size})"
            binding.tvNoHotels.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.actionMessage.observe(this) { msg ->
            if (!msg.isNullOrBlank()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddEditDialog(hotel: AdminHotelItem?) {
        val isEdit = hotel != null
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_hotel, null)
        val etName = dialogView.findViewById<EditText>(R.id.etHotelName)
        val etAddress = dialogView.findViewById<EditText>(R.id.etHotelAddress)
        val etPhone = dialogView.findViewById<EditText>(R.id.etHotelPhone)
        val etDesc = dialogView.findViewById<EditText>(R.id.etHotelDesc)

        if (isEdit) {
            etName.setText(hotel!!.name)
            etAddress.setText(hotel.address ?: "")
            etPhone.setText(hotel.phone ?: "")
            etDesc.setText(hotel.description ?: "")
        }

        AlertDialog.Builder(this)
            .setTitle(if (isEdit) "Edit Hotel" else "Add New Hotel")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val name = etName.text.toString().trim()
                val address = etAddress.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                val desc = etDesc.text.toString().trim()

                if (name.isBlank()) {
                    Toast.makeText(this, "Hotel name cannot be empty", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val status = hotel?.status ?: 1
                viewModel.saveHotel(hotel?.id, name, address, phone, desc, status)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(hotel: AdminHotelItem) {
        AlertDialog.Builder(this)
            .setTitle("Delete Hotel")
            .setMessage("Are you sure you want to delete '${hotel.name}'? If the hotel is referenced by orders, it will be deactivated instead.")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteHotel(hotel.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
