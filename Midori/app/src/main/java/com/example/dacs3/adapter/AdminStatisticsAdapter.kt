package com.example.dacs3.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.dacs3.databinding.ItemAdminRevenueBreakdownBinding
import com.example.dacs3.model.PeriodRevenueItem
import java.text.NumberFormat
import java.util.Locale

class AdminStatisticsAdapter : ListAdapter<PeriodRevenueItem, AdminStatisticsAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemAdminRevenueBreakdownBinding) : RecyclerView.ViewHolder(binding.root) {
        private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))

        fun bind(item: PeriodRevenueItem) {
            binding.tvPeriodLabel.text = item.label
            binding.tvOrderCount.text = "${item.orderCount} paid orders"
            binding.tvPeriodRevenue.text = currencyFormat.format(item.revenue)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminRevenueBreakdownBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<PeriodRevenueItem>() {
        override fun areItemsTheSame(oldItem: PeriodRevenueItem, newItem: PeriodRevenueItem): Boolean =
            oldItem.label == newItem.label

        override fun areContentsTheSame(oldItem: PeriodRevenueItem, newItem: PeriodRevenueItem): Boolean =
            oldItem == newItem
    }
}
