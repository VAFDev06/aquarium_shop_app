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
import com.example.dacs3.adapter.AdminUserAdapter
import com.example.dacs3.databinding.ActivityAdminUserManagementBinding
import com.example.dacs3.model.AdminUserItem
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.AdminRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.viewmodel.AdminUserViewModel
import com.example.dacs3.viewmodel.AdminUserViewModelFactory

class AdminUserManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminUserManagementBinding
    private lateinit var viewModel: AdminUserViewModel
    private lateinit var adapter: AdminUserAdapter

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminUserManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarUserManagement.setNavigationOnClickListener {
            finish()
        }

        val apiService = RetrofitClient.getInstance(this)
        val repository = AdminRepository(apiService)
        val factory = AdminUserViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[AdminUserViewModel::class.java]

        setupRecyclerView()
        observeViewModel()

        viewModel.loadUsers()
    }

    private fun setupRecyclerView() {
        adapter = AdminUserAdapter(
            onEdit = { user -> showEditDialog(user) },
            onToggleStatus = { user -> viewModel.toggleUserStatus(user) },
            onDelete = { user -> confirmDelete(user) }
        )
        binding.rvUsers.layoutManager = LinearLayoutManager(this)
        binding.rvUsers.adapter = adapter
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(this) { loading ->
            binding.pbLoadingUsers.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.users.observe(this) { list ->
            adapter.submitList(list)
            binding.tvUserCountLabel.text = "Registered Users & Guests (${list.size})"
            binding.tvNoUsers.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.actionMessage.observe(this) { msg ->
            if (!msg.isNullOrBlank()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showEditDialog(user: AdminUserItem) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_user, null)
        val etName = dialogView.findViewById<EditText>(R.id.etUserName)
        val etPhone = dialogView.findViewById<EditText>(R.id.etUserPhone)
        val etPassword = dialogView.findViewById<EditText>(R.id.etUserPassword)

        etName.setText(user.name)
        etPhone.setText(user.numberPhone ?: "")

        AlertDialog.Builder(this)
            .setTitle("Edit User Profile")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val name = etName.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                val password = etPassword.text.toString().trim()

                if (name.isBlank()) {
                    Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewModel.updateUser(user.id, name, phone, user.status, if (password.isNotBlank()) password else null)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(user: AdminUserItem) {
        AlertDialog.Builder(this)
            .setTitle("Delete / Deactivate User")
            .setMessage("Are you sure you want to delete '${user.name}'? If the user has past orders, the account will be deactivated instead.")
            .setPositiveButton("Confirm") { _, _ ->
                viewModel.deleteUser(user.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
