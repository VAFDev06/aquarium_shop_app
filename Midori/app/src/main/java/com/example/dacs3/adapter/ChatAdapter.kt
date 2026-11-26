package com.example.dacs3.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.databinding.ItemChatReceivedBinding
import com.example.dacs3.databinding.ItemChatSentBinding
import com.example.dacs3.model.ChatDTO

class ChatAdapter(
    private val currentUserId: Int,
    private val isShopSide: Boolean = false,
    private val targetUserId: Int = -1
) : ListAdapter<ChatDTO, RecyclerView.ViewHolder>(ChatDiffCallback()) {

    companion object {
        private const val VIEW_TYPE_SENT = 1
        private const val VIEW_TYPE_RECEIVED = 2


        private val BASE_IMAGE_URL = com.example.dacs3.BuildConfig.UPLOAD_BASE_URL
    }


    override fun getItemViewType(position: Int): Int {
        val message = getItem(position)
        return if (isShopSide) {
            // Shop side (Admin or Staff):
            // Role 1 (Admin) and Role 2 (Staff) represent SHOP -> VIEW_TYPE_SENT (Right)
            // Role 3 represents Customer -> VIEW_TYPE_RECEIVED (Left)
            if (message.senderRole == 1 || message.senderRole == 2) {
                VIEW_TYPE_SENT
            } else if (message.senderRole == 3) {
                VIEW_TYPE_RECEIVED
            } else if (targetUserId != -1 && message.senderId == targetUserId) {
                VIEW_TYPE_RECEIVED
            } else {
                VIEW_TYPE_SENT
            }
        } else {
            // Customer side:
            // Role 3 or message from current customer -> VIEW_TYPE_SENT (Right)
            // Role 1 or 2 (Shop) or message from others -> VIEW_TYPE_RECEIVED (Left)
            if (message.senderRole == 3 || message.senderId == currentUserId) {
                VIEW_TYPE_SENT
            } else {
                VIEW_TYPE_RECEIVED
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_SENT) {
            val binding = ItemChatSentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            SentMessageViewHolder(binding)
        } else {
            val binding = ItemChatReceivedBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            ReceivedMessageViewHolder(binding)
        }
    }


    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = getItem(position)
        if (holder is SentMessageViewHolder) {
            holder.bind(message)
        } else if (holder is ReceivedMessageViewHolder) {
            holder.bind(message)
        }
    }


    inner class SentMessageViewHolder(private val binding: ItemChatSentBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(chat: ChatDTO) {


            binding.tvTime.text = formatTime(chat.createdAt)

            if (chat.messageType == "image") {

                binding.tvMessage.visibility = View.GONE
                binding.ivChatImage.visibility = View.VISIBLE

                val imageUrl = BASE_IMAGE_URL + chat.message
                Glide.with(binding.root.context)
                    .load(imageUrl)
                    .into(binding.ivChatImage)
            } else {

                binding.ivChatImage.visibility = View.GONE
                binding.tvMessage.visibility = View.VISIBLE
                binding.tvMessage.text = chat.message
            }



        }
    }

    inner class ReceivedMessageViewHolder(private val binding: ItemChatReceivedBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(chat: ChatDTO) {


            binding.tvTime.text = formatTime(chat.createdAt)

            if (chat.messageType == "image") {

                binding.tvMessage.visibility = View.GONE
                binding.ivChatImage.visibility = View.VISIBLE

                val imageUrl = BASE_IMAGE_URL + chat.message
                Glide.with(binding.root.context)
                    .load(imageUrl)
                    .into(binding.ivChatImage)
            } else {

                binding.ivChatImage.visibility = View.GONE
                binding.tvMessage.visibility = View.VISIBLE
                binding.tvMessage.text = chat.message
            }


            binding.tvSenderName.visibility = View.GONE
            if (isShopSide) {
                // Shop viewing message from Customer
                var imageName = chat.senderAvatar ?: ""
                if (imageName.startsWith("upload/")) {
                    imageName = imageName.replaceFirst("upload/", "")
                }

                val fullImageUrl = if (imageName.isNotEmpty() && !imageName.startsWith("http")) {
                    BASE_IMAGE_URL + imageName
                } else {
                    imageName
                }

                Glide.with(binding.root.context)
                    .load(fullImageUrl)
                    .placeholder(R.drawable.logomidori)
                    .error(R.drawable.logomidori)
                    .into(binding.ivAvatar)
            } else {
                // Customer viewing message from Shop (Admin or Staff)
                Glide.with(binding.root.context)
                    .load(R.drawable.logomidori)
                    .placeholder(R.drawable.logomidori)
                    .error(R.drawable.logomidori)
                    .into(binding.ivAvatar)
            }
        }
    }


    private fun formatTime(dateTimeString: String?): String {
        if (dateTimeString.isNullOrEmpty()) return ""
        return try {
            val timePart = if (dateTimeString.contains("T")) {
                dateTimeString.substringAfter("T").substring(0, 5)
            } else {
                dateTimeString.substringAfter(" ").substring(0, 5)
            }
            timePart
        } catch (e: Exception) {
            dateTimeString
        }
    }
}


class ChatDiffCallback : DiffUtil.ItemCallback<ChatDTO>() {
    override fun areItemsTheSame(oldItem: ChatDTO, newItem: ChatDTO): Boolean {
        return oldItem.id == newItem.id
    }


    override fun areContentsTheSame(oldItem: ChatDTO, newItem: ChatDTO): Boolean {
        return oldItem == newItem
    }
}