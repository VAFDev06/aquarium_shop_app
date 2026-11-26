package com.example.dacs3.ui.checkout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.model.CartItemDTO
import java.text.DecimalFormat

class CheckoutItemAdapter(private val items: List<CartItemDTO>) :
    RecyclerView.Adapter<CheckoutItemAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgProduct: ImageView = view.findViewById(R.id.imgCheckoutProduct)
        val tvName: TextView = view.findViewById(R.id.tvCheckoutProductName)
        val tvPrice: TextView = view.findViewById(R.id.tvCheckoutPrice)
        val tvQuantity: TextView = view.findViewById(R.id.tvCheckoutQty)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_checkout, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        holder.tvName.text = item.productName

        val formatter = DecimalFormat("#,###")
        holder.tvPrice.text = "${formatter.format(item.price)}đ"

        holder.tvQuantity.text = "x${item.quantity}"

        // Load ảnh bằng Glide

        val imageUrl = if (!item.productImage.isNullOrEmpty()) {
            if (item.productImage.startsWith("http")) item.productImage else "${com.example.dacs3.BuildConfig.UPLOAD_BASE_URL}${item.productImage}"
        } else null

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.logomidori)
            .error(R.drawable.logomidori)
            .into(holder.imgProduct)
    }

    override fun getItemCount() = items.size
}