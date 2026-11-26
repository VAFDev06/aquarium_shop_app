package com.example.dacs3.ui.checkout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.dacs3.R
import com.example.dacs3.model.AddressDTO

class AddressSelectionAdapter(
    private val addresses: List<AddressDTO>,
    private val onAddressSelected: (AddressDTO) -> Unit,
    private val onEditClick: (AddressDTO) -> Unit
) : RecyclerView.Adapter<AddressSelectionAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvReceiverName)
        val tvPhone: TextView = view.findViewById(R.id.tvReceiverPhone)
        val tvAddress: TextView = view.findViewById(R.id.tvFullAddress)
        val tvEdit: TextView = view.findViewById(R.id.tvEditAddress)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_address_selection, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val address = addresses[position]

        // ĐÃ SỬA: Map với các field mới của mô hình Khách sạn
        holder.tvName.text = address.guestName

        // Tận dụng TextView tvPhone cũ để hiển thị Số phòng cho đẹp
        holder.tvPhone.text = " | Room: ${address.roomNumber}"

        // Backend đã tự nối chuỗi "Phòng xxx - Khách sạn YYY" nên ta chỉ cần truyền thẳng vào
        holder.tvAddress.text = address.fullAddress

        holder.itemView.setOnClickListener {
            addresses.forEach { it.isSelected = false }
            address.isSelected = true
            notifyDataSetChanged()
            onAddressSelected(address)
        }

        holder.tvEdit.setOnClickListener {
            onEditClick(address)
        }
    }

    override fun getItemCount() = addresses.size
}