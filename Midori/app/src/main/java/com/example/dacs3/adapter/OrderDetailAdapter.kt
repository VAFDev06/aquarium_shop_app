package com.example.dacs3.ui.order

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.model.OrderItemDTO
import com.google.android.material.button.MaterialButton


class OrderDetailAdapter(
    private val items: List<OrderItemDTO>,
    private val deliveryStatus: String,
    private val onReviewClick: (Int, Int) -> Unit
) : RecyclerView.Adapter<OrderDetailAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgItem: ImageView = view.findViewById(R.id.imgItem)
        val tvName: TextView = view.findViewById(R.id.tvItemName)
        val tvPrice: TextView = view.findViewById(R.id.tvItemPrice)
        val tvQty: TextView = view.findViewById(R.id.tvItemQty)
        val btnReview: MaterialButton = view.findViewById(R.id.btnReviewProduct)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order_detail, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        holder.tvName.text = item.productName
        holder.tvPrice.text = "${String.format("%,.0f", item.price)}đ"
        holder.tvQty.text = "x${item.quantity}"

        // Xử lý link ảnh an toàn
        val imageUrl = if (!item.productImage.isNullOrEmpty()) {
            if (item.productImage.startsWith("http")) {
                item.productImage
            } else {
                com.example.dacs3.BuildConfig.UPLOAD_BASE_URL + item.productImage
            }
        } else {
            ""
        }

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.logomidori)
            .error(R.drawable.logomidori)
            .into(holder.imgItem)

        // LOGIC HIỆN NÚT ĐÁNH GIÁ (cho ca don delivered, completed, delivered_to_reception)
        val isCompletedStatus = deliveryStatus.equals("delivered", ignoreCase = true) ||
                deliveryStatus.equals("completed", ignoreCase = true) ||
                deliveryStatus.equals("delivered_to_reception", ignoreCase = true)

        if (isCompletedStatus) {
            holder.btnReview.visibility = View.VISIBLE

            if (item.isReviewed) {
                // ĐÃ ĐÁNH GIÁ -> Khóa nút
                holder.btnReview.text = "Reviewed"
                holder.btnReview.isEnabled = false
                holder.btnReview.setBackgroundColor(Color.parseColor("#BDBDBD"))
                holder.btnReview.setIconTintResource(android.R.color.white)
                holder.btnReview.alpha = 1f
            } else {
                // CHƯA ĐÁNH GIÁ -> Mở nút
                holder.btnReview.text = "Write a Review"
                holder.btnReview.isEnabled = true
                holder.btnReview.setBackgroundResource(R.drawable.bg_btn_review)

                holder.btnReview.alpha = 0f
                holder.btnReview.animate().alpha(1f).setDuration(500).start()

                holder.btnReview.setOnClickListener {
                    // ĐÃ SỬA: Ném thêm cái position ra ngoài để Activity biết đang bấm dòng nào
                    onReviewClick(item.productId, position)
                }
            }
        } else {
            holder.btnReview.visibility = View.GONE
        }
    }

    override fun getItemCount() = items.size
}