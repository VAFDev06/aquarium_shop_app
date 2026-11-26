package com.example.dacs3.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.dacs3.R
import com.example.dacs3.model.OrderDTO

class StaffOrderAdapter(
    private val orders: List<OrderDTO>,
    private val onItemClick: (Int) -> Unit
) : RecyclerView.Adapter<StaffOrderAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvOrderId: TextView = view.findViewById(R.id.tvStaffCardOrderId)
        val tvStatus: TextView = view.findViewById(R.id.tvStaffCardStatus)
        val tvHotel: TextView = view.findViewById(R.id.tvStaffCardHotel)
        val tvRoom: TextView = view.findViewById(R.id.tvStaffCardRoom)
        val tvGuest: TextView = view.findViewById(R.id.tvStaffCardGuest)
        val tvStaffName: TextView = view.findViewById(R.id.tvStaffCardStaffName)
        val tvTime: TextView = view.findViewById(R.id.tvStaffCardTime)
        val tvTotal: TextView = view.findViewById(R.id.tvStaffCardTotal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_staff_order, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        val context = holder.itemView.context

        holder.tvOrderId.text = "Order #${order.id}"
        holder.tvHotel.text = order.hotelName ?: "Hotel"
        holder.tvRoom.text = order.roomNumber ?: "Room N/A"
        holder.tvGuest.text = order.guestName ?: "Guest"
        holder.tvStaffName.text = if (!order.staffName.isNullOrBlank()) order.staffName else "Chưa nhận"

        // Format date/time
        holder.tvTime.text = order.orderDate ?: ""

        // Price
        holder.tvTotal.text = "${String.format("%,.0f", order.totalPrice)}đ"

        // Status badge
        val status = order.deliveryStatusStr ?: "pending"
        applyStatusBadge(holder.tvStatus, status, context)

        holder.itemView.setOnClickListener { onItemClick(order.id) }
    }

    private fun applyStatusBadge(tv: TextView, status: String, context: android.content.Context) {
        val (text, bgColor, textColor) = when (status.lowercase()) {
            "pending" -> Triple(context.getString(R.string.label_pending), "#FEF3C7", "#B45309")
            "confirmed" -> Triple(context.getString(R.string.label_confirmed), "#FEF3C7", "#D97706")
            "preparing" -> Triple(context.getString(R.string.label_preparing), "#DBEAFE", "#1D4ED8")
            "delivering" -> Triple(context.getString(R.string.label_delivering), "#EDE9FE", "#6D28D9")
            "delivered_to_reception" -> Triple(context.getString(R.string.label_delivered_reception), "#E0E7FF", "#4338CA")
            "completed" -> Triple(context.getString(R.string.label_completed), "#D1FAE5", "#047857")
            "cancelled" -> Triple(context.getString(R.string.label_cancelled), "#FEE2E2", "#B91C1C")
            else -> Triple(status, "#F1F5F9", "#475569")
        }

        tv.text = text
        tv.setTextColor(Color.parseColor(textColor))

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 16f
            setColor(Color.parseColor(bgColor))
        }
        tv.background = bg
    }

    override fun getItemCount() = orders.size
}
