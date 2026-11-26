package com.example.dacs3.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.dacs3.databinding.ItemAdminCategoryBinding
import com.example.dacs3.model.AdminCategoryItem

class AdminCategoryAdapter(
    private val onEdit: (AdminCategoryItem) -> Unit,
    private val onDelete: (AdminCategoryItem) -> Unit
) : ListAdapter<AdminCategoryItem, AdminCategoryAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemAdminCategoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: AdminCategoryItem,
            onEdit: (AdminCategoryItem) -> Unit,
            onDelete: (AdminCategoryItem) -> Unit
        ) {
            binding.tvCategoryName.text = item.name

            if (!item.description.isNullOrBlank()) {
                binding.tvCategoryDescription.text = item.description
                binding.tvCategoryDescription.visibility = View.VISIBLE
            } else {
                binding.tvCategoryDescription.text = "No description provided"
                binding.tvCategoryDescription.visibility = View.VISIBLE
            }

            val productCount = item.productCount
            binding.tvCategoryProductCount.text = if (productCount == 1) "1 product" else "$productCount products"

            binding.btnEditCategory.setOnClickListener { onEdit(item) }
            binding.btnDeleteCategory.setOnClickListener { onDelete(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onEdit, onDelete)
    }

    companion object DiffCallback : DiffUtil.ItemCallback<AdminCategoryItem>() {
        override fun areItemsTheSame(oldItem: AdminCategoryItem, newItem: AdminCategoryItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: AdminCategoryItem, newItem: AdminCategoryItem): Boolean =
            oldItem == newItem
    }
}
