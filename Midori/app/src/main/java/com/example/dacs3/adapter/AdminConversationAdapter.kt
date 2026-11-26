package com.example.dacs3.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.model.ConversationItem
import com.google.android.material.imageview.ShapeableImageView

class AdminConversationAdapter(
    private var conversations: List<ConversationItem>,
    private val onItemClick: (ConversationItem) -> Unit
) : RecyclerView.Adapter<AdminConversationAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivAvatar: ShapeableImageView = view.findViewById(R.id.ivUserAvatar)
        val tvUserName: TextView = view.findViewById(R.id.tvUserName)
        val tvLastMessage: TextView = view.findViewById(R.id.tvLastMessage)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
        val tvUnreadBadge: TextView = view.findViewById(R.id.tvUnreadBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_conversation, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = conversations[position]
        holder.tvUserName.text = item.userName ?: "Guest #${item.userId}"
        holder.tvLastMessage.text = item.lastMessage ?: "No messages yet"
        holder.tvTime.text = item.lastMessageTime?.takeLast(8) ?: ""

        if (item.unreadCount > 0) {
            holder.tvUnreadBadge.text = item.unreadCount.toString()
            holder.tvUnreadBadge.visibility = View.VISIBLE
        } else {
            holder.tvUnreadBadge.visibility = View.GONE
        }

        val avatarUrl = if (!item.userAvatar.isNullOrEmpty()) {
            if (item.userAvatar.startsWith("http")) item.userAvatar else "${com.example.dacs3.BuildConfig.UPLOAD_BASE_URL}${item.userAvatar}"
        } else null

        Glide.with(holder.itemView.context)
            .load(avatarUrl)
            .placeholder(R.drawable.logomidori)
            .error(R.drawable.logomidori)
            .into(holder.ivAvatar)

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    override fun getItemCount() = conversations.size

    fun updateList(newList: List<ConversationItem>) {
        conversations = newList
        notifyDataSetChanged()
    }
}
