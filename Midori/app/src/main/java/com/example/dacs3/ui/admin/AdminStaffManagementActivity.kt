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
import com.example.dacs3.adapter.AdminStaffAdapter
import com.example.dacs3.databinding.ActivityAdminStaffManagementBinding
import com.example.dacs3.model.AdminStaffItem
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.AdminRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.viewmodel.AdminStaffViewModel
import com.example.dacs3.viewmodel.AdminStaffViewModelFactory

class AdminStaffManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminStaffManagementBinding
    private lateinit var viewModel: AdminStaffViewModel
    private lateinit var adapter: AdminStaffAdapter

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminStaffManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarStaffManagement.setNavigationOnClickListener {
            finish()
        }

        val apiService = RetrofitClient.getInstance(this)
        val repository = AdminRepository(apiService)
        val factory = AdminStaffViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[AdminStaffViewModel::class.java]

        setupRecyclerView()
        setupListeners()
        observeViewModel()

        viewModel.loadStaff()
    }

    private fun setupRecyclerView() {
        adapter = AdminStaffAdapter(
            onEdit = { staff -> showAddEditDialog(staff) },
            onToggleStatus = { staff -> viewModel.toggleStaffStatus(staff) },
            onDelete = { staff -> confirmDelete(staff) }
        )
        binding.rvStaff.layoutManager = LinearLayoutManager(this)
        binding.rvStaff.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnAddStaff.setOnClickListener {
            showAddEditDialog(null)
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(this) { loading ->
            binding.pbLoadingStaff.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.staffList.observe(this) { list ->
            adapter.submitList(list)
            binding.tvStaffCountLabel.text = "Staff Members (${list.size})"
            binding.tvNoStaff.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.actionMessage.observe(this) { msg ->
            if (!msg.isNullOrBlank()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddEditDialog(staff: AdminStaffItem?) {
        val isEdit = staff != null
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_staff, null)
        val etName = dialogView.findViewById<EditText>(R.id.etStaffName)
        val etEmail = dialogView.findViewById<EditText>(R.id.etStaffEmail)
        val etPhone = dialogView.findViewById<EditText>(R.id.etStaffPhone)
        val etPassword = dialogView.findViewById<EditText>(R.id.etStaffPassword)

        if (isEdit) {
            etName.setText(staff!!.name)
            etEmail.setText(staff.email)
            etEmail.isEnabled = false // email cannot be altered
            etPhone.setText(staff.numberPhone ?: "")
            etPassword.hint = "Leave empty to keep current password"
        }

        AlertDialog.Builder(this)
            .setTitle(if (isEdit) "Edit Staff Member" else "Add New Staff (Role = 2)")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val name = etName.text.toString().trim()
                val email = etEmail.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                val password = etPassword.text.toString().trim()

                if (name.isBlank()) {
                    Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (!isEdit) {
                    if (email.isBlank()) {
                        Toast.makeText(this, "Email is required", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    viewModel.createStaff(name, email, phone, if (password.isNotBlank()) password else null)
                } else {
                    viewModel.updateStaff(staff!!.id, name, phone, staff.status, if (password.isNotBlank()) password else null)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(staff: AdminStaffItem) {
        AlertDialog.Builder(this)
            .setTitle("Remove Staff Member")
            .setMessage("Are you sure you want to remove staff '${staff.name}'? If they have orders assigned, they will be deactivated instead.")
            .setPositiveButton("Remove") { _, _ ->
                viewModel.deleteStaff(staff.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
