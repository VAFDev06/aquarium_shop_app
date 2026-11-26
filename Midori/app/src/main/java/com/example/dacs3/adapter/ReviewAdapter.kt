package com.example.dacs3.adapter


import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.databinding.ItemReviewBinding
import com.example.dacs3.model.ReviewDTO

class ReviewAdapter: RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder>() {
    private var reviewList = listOf<ReviewDTO>()

    private val BASE_IMAGE_URL = com.example.dacs3.BuildConfig.UPLOAD_BASE_URL

    fun submitList(list: List<ReviewDTO>) {
        reviewList = list
        notifyDataSetChanged()
    }

    inner class ReviewViewHolder(val binding: ItemReviewBinding) : RecyclerView.ViewHolder(binding.root){
        fun bind(review: ReviewDTO) {
            binding.tvReviewerName.text = review.reviewerName
            binding.ratingBar.rating = review.rating.toFloat()
            binding.tvReviewComment.text = review.comment
            binding.tvReviewDate.text = review.createdAt.toString().substringBefore("T")

            val imageList = review.imageList
            if (imageList.isNotEmpty()) {
                binding.scrollReviewImages.visibility = View.VISIBLE
                binding.layoutReviewImagesContainer.removeAllViews()
                val density = binding.root.context.resources.displayMetrics.density

                for (img in imageList) {
                    var imageName = img
                    if (imageName.startsWith("upload/")) {
                        imageName = imageName.replaceFirst("upload/", "")
                    }
                    val fullImageUrl = BASE_IMAGE_URL + imageName

                    val iv = com.google.android.material.imageview.ShapeableImageView(binding.root.context).apply {
                        val size = (80 * density).toInt()
                        val margin = (8 * density).toInt()
                        layoutParams = android.widget.LinearLayout.LayoutParams(size, size).apply {
                            setMargins(0, 0, margin, 0)
                        }
                        scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                        shapeAppearanceModel = shapeAppearanceModel.toBuilder()
                            .setAllCornerSizes(8 * density)
                            .build()
                    }
                    Glide.with(binding.root.context)
                        .load(fullImageUrl)
                        .placeholder(R.drawable.logomidori)
                        .error(R.drawable.logomidori)
                        .into(iv)

                    binding.layoutReviewImagesContainer.addView(iv)
                }
                binding.ivReviewImage.visibility = View.GONE
            } else {
                binding.scrollReviewImages.visibility = View.GONE
                binding.ivReviewImage.visibility = View.GONE
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ReviewAdapter.ReviewViewHolder {
        val binding = ItemReviewBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ReviewViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReviewAdapter.ReviewViewHolder, position: Int) {
        holder.bind(reviewList[position])
    }

    override fun getItemCount(): Int = reviewList.size
}