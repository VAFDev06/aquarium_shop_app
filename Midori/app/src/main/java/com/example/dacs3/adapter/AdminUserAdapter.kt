package com.example.dacs3.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.dacs3.databinding.ItemAdminUserBinding
import com.example.dacs3.model.AdminUserItem

class AdminUserAdapter(
    private val onEdit: (AdminUserItem) -> Unit,
    private val onToggleStatus: (AdminUserItem) -> Unit,
    private val onDelete: (AdminUserItem) -> Unit
) : ListAdapter<AdminUserItem, AdminUserAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemAdminUserBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: AdminUserItem,
            onEdit: (AdminUserItem) -> Unit,
            onToggleStatus: (AdminUserItem) -> Unit,
            onDelete: (AdminUserItem) -> Unit
        ) {
            binding.tvUserName.text = item.name
            binding.tvUserEmail.text = item.email
            binding.tvUserPhone.text = "Phone: ${if (!item.numberPhone.isNullOrBlank()) item.numberPhone else "N/A"}"
            binding.tvUserCreatedAt.text = "Joined: ${item.createdAt ?: "N/A"}"

            binding.tvUserRoleBadge.text = item.roleName?.uppercase() ?: "USER"

            if (item.status == 1) {
                binding.tvUserStatusBadge.text = "Active"
                binding.tvUserStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"))
                binding.tvUserStatusBadge.setTextColor(Color.parseColor("#16A34A"))
                binding.btnToggleUserStatus.text = "Deactivate"
            } else {
                binding.tvUserStatusBadge.text = "Inactive"
                binding.tvUserStatusBadge.setBackgroundColor(Color.parseColor("#FEE2E2"))
                binding.tvUserStatusBadge.setTextColor(Color.parseColor("#DC2626"))
                binding.btnToggleUserStatus.text = "Activate"
            }

            binding.btnEditUser.setOnClickListener { onEdit(item) }
            binding.btnToggleUserStatus.setOnClickListener { onToggleStatus(item) }
            binding.btnDeleteUser.setOnClickListener { onDelete(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onEdit, onToggleStatus, onDelete)
    }

    companion object DiffCallback : DiffUtil.ItemCallback<AdminUserItem>() {
        override fun areItemsTheSame(oldItem: AdminUserItem, newItem: AdminUserItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: AdminUserItem, newItem: AdminUserItem): Boolean =
            oldItem == newItem
    }
}
