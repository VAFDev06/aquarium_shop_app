package com.example.dacs3.ui.blog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.databinding.FragmentBlogDetailBinding
import com.example.dacs3.model.BlogDTO

class blogDetailFragment : Fragment() {

    private var _binding: FragmentBlogDetailBinding? = null
    private val binding get() = _binding!!
    private val BASE_IMAGE_URL = com.example.dacs3.BuildConfig.UPLOAD_BASE_URL

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBlogDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBackDetail.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        val blog = arguments?.getSerializable("BLOG_DATA") as? BlogDTO

        if (blog != null) {
            binding.tvDetailCategory.text = blog.categoryName ?: "CHƯA PHÂN LOẠI"
            binding.tvDetailTitle.text = blog.title
            binding.tvDetailDescription.text = blog.description
            binding.tvDetailContent.text = blog.content


            binding.tvDetailDate.text = "Post on: ${blog.createdAt?.substringBefore("T")}"


            var imageName = blog.image ?: ""
            if (imageName.startsWith("upload/")) imageName = imageName.replaceFirst("upload/", "")
            val fullUrl = if (imageName.startsWith("http")) imageName else BASE_IMAGE_URL + imageName

            Glide.with(this)
                .load(fullUrl)
                .placeholder(R.drawable.logomidori)
                .error(R.drawable.logomidori)
                .into(binding.ivDetailHeader)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}