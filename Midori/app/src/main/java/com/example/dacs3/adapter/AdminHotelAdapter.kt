package com.example.dacs3.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.dacs3.databinding.ItemAdminHotelBinding
import com.example.dacs3.model.AdminHotelItem

class AdminHotelAdapter(
    private val onEdit: (AdminHotelItem) -> Unit,
    private val onToggleStatus: (AdminHotelItem) -> Unit,
    private val onDelete: (AdminHotelItem) -> Unit
) : ListAdapter<AdminHotelItem, AdminHotelAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemAdminHotelBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: AdminHotelItem,
            onEdit: (AdminHotelItem) -> Unit,
            onToggleStatus: (AdminHotelItem) -> Unit,
            onDelete: (AdminHotelItem) -> Unit
        ) {
            binding.tvHotelName.text = item.name
            binding.tvHotelAddress.text = item.address ?: "No address provided"
            binding.tvHotelPhone.text = "Phone: ${item.phone ?: "N/A"}"

            if (item.status == 1) {
                binding.tvHotelStatusBadge.text = "Active"
                binding.tvHotelStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"))
                binding.tvHotelStatusBadge.setTextColor(Color.parseColor("#16A34A"))
                binding.btnToggleHotelStatus.text = "Deactivate"
            } else {
                binding.tvHotelStatusBadge.text = "Inactive"
                binding.tvHotelStatusBadge.setBackgroundColor(Color.parseColor("#FEE2E2"))
                binding.tvHotelStatusBadge.setTextColor(Color.parseColor("#DC2626"))
                binding.btnToggleHotelStatus.text = "Activate"
            }

            binding.btnEditHotel.setOnClickListener { onEdit(item) }
            binding.btnToggleHotelStatus.setOnClickListener { onToggleStatus(item) }
            binding.btnDeleteHotel.setOnClickListener { onDelete(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminHotelBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onEdit, onToggleStatus, onDelete)
    }

    companion object DiffCallback : DiffUtil.ItemCallback<AdminHotelItem>() {
        override fun areItemsTheSame(oldItem: AdminHotelItem, newItem: AdminHotelItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: AdminHotelItem, newItem: AdminHotelItem): Boolean =
            oldItem == newItem
    }
}
