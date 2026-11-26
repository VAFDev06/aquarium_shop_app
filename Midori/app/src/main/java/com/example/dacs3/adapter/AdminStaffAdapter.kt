package com.example.dacs3.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.dacs3.databinding.ItemAdminStaffBinding
import com.example.dacs3.model.AdminStaffItem

class AdminStaffAdapter(
    private val onEdit: (AdminStaffItem) -> Unit,
    private val onToggleStatus: (AdminStaffItem) -> Unit,
    private val onDelete: (AdminStaffItem) -> Unit
) : ListAdapter<AdminStaffItem, AdminStaffAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemAdminStaffBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: AdminStaffItem,
            onEdit: (AdminStaffItem) -> Unit,
            onToggleStatus: (AdminStaffItem) -> Unit,
            onDelete: (AdminStaffItem) -> Unit
        ) {
            binding.tvStaffName.text = item.name
            binding.tvStaffEmail.text = item.email
            binding.tvStaffPhone.text = "Phone: ${if (!item.numberPhone.isNullOrBlank()) item.numberPhone else "N/A"}"

            if (item.status == 1) {
                binding.tvStaffStatusBadge.text = "Active"
                binding.tvStaffStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"))
                binding.tvStaffStatusBadge.setTextColor(Color.parseColor("#16A34A"))
                binding.btnToggleStaffStatus.text = "Deactivate"
            } else {
                binding.tvStaffStatusBadge.text = "Inactive"
                binding.tvStaffStatusBadge.setBackgroundColor(Color.parseColor("#FEE2E2"))
                binding.tvStaffStatusBadge.setTextColor(Color.parseColor("#DC2626"))
                binding.btnToggleStaffStatus.text = "Activate"
            }

            binding.btnEditStaff.setOnClickListener { onEdit(item) }
            binding.btnToggleStaffStatus.setOnClickListener { onToggleStatus(item) }
            binding.btnDeleteStaff.setOnClickListener { onDelete(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminStaffBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onEdit, onToggleStatus, onDelete)
    }

    companion object DiffCallback : DiffUtil.ItemCallback<AdminStaffItem>() {
        override fun areItemsTheSame(oldItem: AdminStaffItem, newItem: AdminStaffItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: AdminStaffItem, newItem: AdminStaffItem): Boolean =
            oldItem == newItem
    }
}
