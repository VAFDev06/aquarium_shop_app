package com.example.dacs3.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dacs3.BuildConfig
import com.example.dacs3.R
import com.example.dacs3.databinding.ItemAdminTopProductBinding
import com.example.dacs3.model.TopProductItem
import java.text.NumberFormat
import java.util.Locale

class AdminTopProductsAdapter : ListAdapter<TopProductItem, AdminTopProductsAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemAdminTopProductBinding) : RecyclerView.ViewHolder(binding.root) {
        private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))

        fun bind(item: TopProductItem) {
            binding.tvRank.text = item.rank.toString()
            binding.tvProductName.text = item.productName
            binding.tvSoldQuantity.text = "Sold: ${item.totalQuantity} units"
            binding.tvTotalSales.text = currencyFormat.format(item.totalSales)

            val imageUrl = if (!item.image.isNullOrEmpty()) {
                if (item.image.startsWith("http")) item.image
                else "${BuildConfig.UPLOAD_BASE_URL}${item.image}"
            } else null

            Glide.with(binding.root.context)
                .load(imageUrl)
                .placeholder(R.drawable.logomidori)
                .error(R.drawable.logomidori)
                .into(binding.ivProductImage)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminTopProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<TopProductItem>() {
        override fun areItemsTheSame(oldItem: TopProductItem, newItem: TopProductItem): Boolean =
            oldItem.productId == newItem.productId

        override fun areContentsTheSame(oldItem: TopProductItem, newItem: TopProductItem): Boolean =
            oldItem == newItem
    }
}
