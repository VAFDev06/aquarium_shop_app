package com.example.dacs3.ui.admin

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.R
import com.example.dacs3.adapter.AdminCategoryAdapter
import com.example.dacs3.databinding.ActivityAdminCategoryManagementBinding
import com.example.dacs3.model.AdminCategoryItem
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.AdminRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.viewmodel.AdminCategoryViewModel
import com.example.dacs3.viewmodel.AdminCategoryViewModelFactory
import com.google.android.material.textfield.TextInputEditText

class AdminCategoryManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminCategoryManagementBinding
    private lateinit var viewModel: AdminCategoryViewModel
    private lateinit var adapter: AdminCategoryAdapter

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminCategoryManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarCategoryManagement.setNavigationOnClickListener {
            finish()
        }

        val apiService = RetrofitClient.getInstance(this)
        val repository = AdminRepository(apiService)
        val factory = AdminCategoryViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[AdminCategoryViewModel::class.java]

        setupRecyclerView()
        setupListeners()
        observeViewModel()

        viewModel.loadCategories()
    }

    private fun setupRecyclerView() {
        adapter = AdminCategoryAdapter(
            onEdit = { category -> showAddEditDialog(category) },
            onDelete = { category -> confirmDelete(category) }
        )
        binding.rvCategories.layoutManager = LinearLayoutManager(this)
        binding.rvCategories.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnAddCategory.setOnClickListener {
            showAddEditDialog(null)
        }

        binding.swipeRefreshCategories.setOnRefreshListener {
            viewModel.loadCategories()
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(this) { loading ->
            binding.pbLoadingCategories.visibility = if (loading && !binding.swipeRefreshCategories.isRefreshing) View.VISIBLE else View.GONE
            if (!loading) {
                binding.swipeRefreshCategories.isRefreshing = false
            }
        }

        viewModel.categories.observe(this) { list ->
            adapter.submitList(list)
            binding.tvCategoryCountLabel.text = "Product Categories (${list.size})"
            binding.tvNoCategories.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.actionMessage.observe(this) { msg ->
            if (!msg.isNullOrBlank()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.errorMessage.observe(this) { err ->
            if (!err.isNullOrBlank()) {
                AlertDialog.Builder(this)
                    .setTitle("Category Notice")
                    .setMessage(err)
                    .setPositiveButton("OK", null)
                    .show()
            }
        }
    }

    private fun showAddEditDialog(category: AdminCategoryItem?) {
        val isEdit = category != null
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_category, null)
        val etName = dialogView.findViewById<TextInputEditText>(R.id.etCategoryName)
        val etDesc = dialogView.findViewById<TextInputEditText>(R.id.etCategoryDesc)

        if (isEdit) {
            etName.setText(category!!.name)
            etDesc.setText(category.description ?: "")
        }

        AlertDialog.Builder(this)
            .setTitle(if (isEdit) "Edit Category" else "New Category")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val name = etName.text.toString().trim()
                val desc = etDesc.text.toString().trim()

                if (name.isBlank()) {
                    Toast.makeText(this, "Category name cannot be empty", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewModel.saveCategory(
                    id = category?.id,
                    name = name,
                    description = desc
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(category: AdminCategoryItem) {
        if (category.productCount > 0) {
            AlertDialog.Builder(this)
                .setTitle("Cannot Delete Category")
                .setMessage("Category '${category.name}' is currently used by ${category.productCount} product(s).\n\nPlease reassign or delete the products before deleting this category.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Delete Category")
            .setMessage("Are you sure you want to delete '${category.name}'?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteCategory(category.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
