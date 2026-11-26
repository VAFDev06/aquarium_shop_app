package com.example.dacs3.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.model.AdminProductItem
import com.google.android.material.imageview.ShapeableImageView
import java.text.NumberFormat
import java.util.Locale

class AdminProductAdapter(
    private var products: List<AdminProductItem>,
    private val onEditClick: (AdminProductItem) -> Unit,
    private val onDeleteClick: ((AdminProductItem) -> Unit)? = null
) : RecyclerView.Adapter<AdminProductAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivProductImage: ShapeableImageView = view.findViewById(R.id.ivProductImage)
        val tvProductName: TextView = view.findViewById(R.id.tvProductName)
        val tvProductCategory: TextView = view.findViewById(R.id.tvProductCategory)
        val tvProductPrice: TextView = view.findViewById(R.id.tvProductPrice)
        val tvProductStock: TextView = view.findViewById(R.id.tvProductStock)
        val tvProductStatus: TextView = view.findViewById(R.id.tvProductStatus)
        val btnEditProduct: ImageButton = view.findViewById(R.id.btnEditProduct)
        val btnDeleteProduct: ImageButton = view.findViewById(R.id.btnDeleteProduct)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_product, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = products[position]

        holder.tvProductName.text = item.name
        holder.tvProductCategory.text = "Category: ${item.categoryName ?: "General"}"
        val currencyFormat = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))
        holder.tvProductPrice.text = currencyFormat.format(item.price)
        holder.tvProductStock.text = "Stock: ${item.quantity}"

        if (item.status == 1) {
            holder.tvProductStatus.text = "Active"
            holder.tvProductStatus.setTextColor(Color.parseColor("#166534"))
            holder.tvProductStatus.setBackgroundColor(Color.parseColor("#DCFCE7"))
        } else {
            holder.tvProductStatus.text = "Inactive"
            holder.tvProductStatus.setTextColor(Color.parseColor("#991B1B"))
            holder.tvProductStatus.setBackgroundColor(Color.parseColor("#FEE2E2"))
        }

        val imageUrl = if (!item.image.isNullOrEmpty()) {
            if (item.image.startsWith("http")) item.image else "${com.example.dacs3.BuildConfig.UPLOAD_BASE_URL}${item.image}"
        } else null

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.logomidori)
            .error(R.drawable.logomidori)
            .into(holder.ivProductImage)

        holder.btnEditProduct.visibility = View.VISIBLE
        holder.btnEditProduct.setOnClickListener { onEditClick(item) }
        holder.itemView.setOnClickListener { onEditClick(item) }

        if (onDeleteClick != null) {
            holder.btnDeleteProduct.visibility = View.VISIBLE
            holder.btnDeleteProduct.setOnClickListener { onDeleteClick(item) }
        } else {
            holder.btnDeleteProduct.visibility = View.GONE
            holder.btnDeleteProduct.setOnClickListener(null)
        }
    }

    override fun getItemCount() = products.size

    fun updateList(newList: List<AdminProductItem>) {
        products = newList
        notifyDataSetChanged()
    }
}
