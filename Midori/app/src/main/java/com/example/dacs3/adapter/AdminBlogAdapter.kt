package com.example.dacs3.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.dacs3.databinding.ItemAdminBlogBinding
import com.example.dacs3.model.AdminBlogItem

class AdminBlogAdapter(
    private val onEdit: (AdminBlogItem) -> Unit,
    private val onTogglePublish: (AdminBlogItem) -> Unit,
    private val onDelete: (AdminBlogItem) -> Unit
) : ListAdapter<AdminBlogItem, AdminBlogAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemAdminBlogBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: AdminBlogItem,
            onEdit: (AdminBlogItem) -> Unit,
            onTogglePublish: (AdminBlogItem) -> Unit,
            onDelete: (AdminBlogItem) -> Unit
        ) {
            binding.tvBlogTitle.text = item.title
            binding.tvBlogDescription.text = item.description ?: (item.content?.take(80) ?: "No description")
            binding.tvBlogMeta.text = "By ${item.author ?: "Admin"} • ${item.createdAt ?: ""}"

            if (item.status == 1) {
                binding.tvBlogStatusBadge.text = "Published"
                binding.tvBlogStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"))
                binding.tvBlogStatusBadge.setTextColor(Color.parseColor("#16A34A"))
                binding.btnTogglePublish.text = "Unpublish"
            } else {
                binding.tvBlogStatusBadge.text = "Draft"
                binding.tvBlogStatusBadge.setBackgroundColor(Color.parseColor("#FEF3C7"))
                binding.tvBlogStatusBadge.setTextColor(Color.parseColor("#B45309"))
                binding.btnTogglePublish.text = "Publish"
            }

            var imageName = item.image ?: ""
            if (imageName.startsWith("upload/")) imageName = imageName.replaceFirst("upload/", "")
            val fullUrl = if (imageName.startsWith("http")) imageName else "${com.example.dacs3.BuildConfig.UPLOAD_BASE_URL}$imageName"
            com.bumptech.glide.Glide.with(binding.root.context)
                .load(fullUrl)
                .placeholder(com.example.dacs3.R.drawable.logomidori)
                .error(com.example.dacs3.R.drawable.logomidori)
                .into(binding.ivAdminBlogThumbnail)

            binding.btnEditBlog.setOnClickListener { onEdit(item) }
            binding.btnTogglePublish.setOnClickListener { onTogglePublish(item) }
            binding.btnDeleteBlog.setOnClickListener { onDelete(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminBlogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onEdit, onTogglePublish, onDelete)
    }

    companion object DiffCallback : DiffUtil.ItemCallback<AdminBlogItem>() {
        override fun areItemsTheSame(oldItem: AdminBlogItem, newItem: AdminBlogItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: AdminBlogItem, newItem: AdminBlogItem): Boolean =
            oldItem == newItem
    }
}
