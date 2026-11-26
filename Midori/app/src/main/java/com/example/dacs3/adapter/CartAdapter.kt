package com.example.dacs3.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.model.CartItemDTO

class CartAdapter(
    private val items: MutableList<CartItemDTO>,
    private val onTotalChanged: () -> Unit,
    private val onDeleteClick: (CartItemDTO, Int) -> Unit,
    private val onQuantityChanged: (CartItemDTO) -> Unit
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cbSelect: CheckBox = view.findViewById(R.id.cbCartItem)
        val imgProduct: ImageView = view.findViewById(R.id.imgCartProduct)
        val tvName: TextView = view.findViewById(R.id.tvCartProductName)
        val tvPrice: TextView = view.findViewById(R.id.tvCartPrice)
        val etQty: EditText = view.findViewById(R.id.etCartQty)
        val btnMinus: TextView = view.findViewById(R.id.btnCartMinus)
        val btnPlus: TextView = view.findViewById(R.id.btnCartPlus)
        val btnDelete: ImageView = view.findViewById(R.id.btnDeleteCartItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        holder.tvName.text = item.productName
        holder.tvPrice.text = "${String.format("%,.0f", item.price)}đ"
        holder.etQty.setText(item.quantity.toString())

        holder.cbSelect.setOnCheckedChangeListener(null)
        holder.cbSelect.isChecked = item.isSelected

        val imageUrl = if (!item.productImage.isNullOrEmpty()) {
            if (item.productImage.startsWith("http")) item.productImage else "${com.example.dacs3.BuildConfig.UPLOAD_BASE_URL}${item.productImage}"
        } else null

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.logomidori)
            .error(R.drawable.logomidori)
            .into(holder.imgProduct)

        holder.btnDelete.setOnClickListener {
            onDeleteClick(item, holder.adapterPosition)
        }

        holder.cbSelect.setOnCheckedChangeListener { _, isChecked ->
            item.isSelected = isChecked
            onTotalChanged()
        }

        holder.btnMinus.setOnClickListener {
            val current = holder.etQty.text.toString().trim().toIntOrNull() ?: item.quantity
            if (current > 1) {
                val newQty = current - 1
                item.quantity = newQty
                holder.etQty.setText(newQty.toString())
                if (item.isSelected) onTotalChanged()
                onQuantityChanged(item)
            }
        }

        holder.btnPlus.setOnClickListener {
            val current = holder.etQty.text.toString().trim().toIntOrNull() ?: item.quantity
            val newQty = current + 1
            item.quantity = newQty
            holder.etQty.setText(newQty.toString())
            if (item.isSelected) onTotalChanged()
            onQuantityChanged(item)
        }

        holder.etQty.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val parsed = holder.etQty.text.toString().trim().toIntOrNull()
                if (parsed == null || parsed < 1) {
                    item.quantity = 1
                    holder.etQty.setText("1")
                } else {
                    item.quantity = parsed
                }
                if (item.isSelected) onTotalChanged()
                onQuantityChanged(item)
            }
        }
    }

    override fun getItemCount() = items.size
}