package com.example.dacs3.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.databinding.ItemBlogBinding
import com.example.dacs3.model.BlogDTO
import java.text.SimpleDateFormat
import java.util.Locale

class BlogAdapter(private val onItemClick: (BlogDTO) -> Unit) :
    ListAdapter<BlogDTO, BlogAdapter.BlogViewHolder>(BlogDiffCallback()) {

    private val BASE_IMAGE_URL = com.example.dacs3.BuildConfig.UPLOAD_BASE_URL

    inner class BlogViewHolder(val binding: ItemBlogBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(blog: BlogDTO) {
            binding.tvBlogTitle.text = blog.title
            binding.tvBlogCategory.text = blog.categoryName ?: "Uncategorized"

            binding.tvBlogDate.text = formatDate(blog.createdAt)

            var imageName = blog.image ?: ""
            if (imageName.startsWith("upload/")) imageName = imageName.replaceFirst("upload/", "")
            val fullUrl = if (imageName.startsWith("http")) imageName else BASE_IMAGE_URL + imageName

            Glide.with(binding.root.context)
                .load(fullUrl)
                .placeholder(R.drawable.logomidori)
                .error(R.drawable.logomidori)
                .into(binding.ivBlogThumbnail)

            binding.root.setOnClickListener {
                onItemClick(blog)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BlogViewHolder {
        val binding = ItemBlogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BlogViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BlogViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    private fun formatDate(dateString: String?): String {
        if (dateString.isNullOrEmpty()) return ""
        try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = parser.parse(dateString)
            return if (date != null) formatter.format(date) else dateString
        } catch (e: Exception) {
            return dateString.substringBefore(" ")
        }
    }
}

class BlogDiffCallback : DiffUtil.ItemCallback<BlogDTO>() {
    override fun areItemsTheSame(oldItem: BlogDTO, newItem: BlogDTO) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: BlogDTO, newItem: BlogDTO) = oldItem == newItem
}