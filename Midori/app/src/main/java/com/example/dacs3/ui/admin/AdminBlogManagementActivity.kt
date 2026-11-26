package com.example.dacs3.ui.admin

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.R
import com.example.dacs3.adapter.AdminBlogAdapter
import com.example.dacs3.databinding.ActivityAdminBlogManagementBinding
import com.example.dacs3.model.AdminBlogItem
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.AdminRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.viewmodel.AdminBlogViewModel
import com.example.dacs3.viewmodel.AdminBlogViewModelFactory

class AdminBlogManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBlogManagementBinding
    private lateinit var viewModel: AdminBlogViewModel
    private lateinit var adapter: AdminBlogAdapter

    private var tempBlogImageFile: java.io.File? = null
    private var currentBlogPreviewIv: android.widget.ImageView? = null

    private val takeBlogPhotoLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            val file = saveBitmapToTempFile(bitmap)
            tempBlogImageFile = file
            currentBlogPreviewIv?.setImageBitmap(bitmap)
        }
    }

    private val pickBlogGalleryLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                val inputStream = contentResolver.openInputStream(uri)
                val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    val file = saveBitmapToTempFile(bitmap)
                    tempBlogImageFile = file
                    currentBlogPreviewIv?.setImageBitmap(bitmap)
                }
            } catch (e: Exception) {
                Toast.makeText(this, "Failed to load selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminBlogManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarBlogManagement.setNavigationOnClickListener {
            finish()
        }

        val apiService = RetrofitClient.getInstance(this)
        val repository = AdminRepository(apiService)
        val factory = AdminBlogViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[AdminBlogViewModel::class.java]

        setupRecyclerView()
        setupListeners()
        observeViewModel()

        viewModel.loadBlogs()
    }

    private fun setupRecyclerView() {
        adapter = AdminBlogAdapter(
            onEdit = { blog -> showAddEditDialog(blog) },
            onTogglePublish = { blog -> viewModel.togglePublish(blog) },
            onDelete = { blog -> confirmDelete(blog) }
        )
        binding.rvBlogs.layoutManager = LinearLayoutManager(this)
        binding.rvBlogs.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnAddBlog.setOnClickListener {
            showAddEditDialog(null)
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(this) { loading ->
            binding.pbLoadingBlogs.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.blogs.observe(this) { list ->
            adapter.submitList(list)
            binding.tvBlogCountLabel.text = "Resort News & Articles (${list.size})"
            binding.tvNoBlogs.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.actionMessage.observe(this) { msg ->
            if (!msg.isNullOrBlank()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddEditDialog(blog: AdminBlogItem?) {
        val isEdit = blog != null
        tempBlogImageFile = null
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_blog, null)
        val etTitle = dialogView.findViewById<EditText>(R.id.etBlogTitle)
        val etDesc = dialogView.findViewById<EditText>(R.id.etBlogDesc)
        val etContent = dialogView.findViewById<EditText>(R.id.etBlogContent)
        val etAuthor = dialogView.findViewById<EditText>(R.id.etBlogAuthor)
        val ivPreview = dialogView.findViewById<android.widget.ImageView>(R.id.ivBlogPreview)
        val btnTakePhoto = dialogView.findViewById<android.widget.Button>(R.id.btnBlogTakePhoto)
        val btnPickGallery = dialogView.findViewById<android.widget.Button>(R.id.btnBlogPickGallery)

        currentBlogPreviewIv = ivPreview

        if (isEdit) {
            etTitle.setText(blog!!.title)
            etDesc.setText(blog.description ?: "")
            etContent.setText(blog.content ?: "")
            etAuthor.setText(blog.author ?: "Admin")

            var imageName = blog.image ?: ""
            if (imageName.startsWith("upload/")) imageName = imageName.replaceFirst("upload/", "")
            val fullUrl = if (imageName.startsWith("http")) imageName else "${com.example.dacs3.BuildConfig.UPLOAD_BASE_URL}$imageName"
            com.bumptech.glide.Glide.with(this)
                .load(fullUrl)
                .placeholder(R.drawable.logomidori)
                .error(R.drawable.logomidori)
                .into(ivPreview)
        }

        btnTakePhoto.setOnClickListener {
            takeBlogPhotoLauncher.launch(null)
        }

        btnPickGallery.setOnClickListener {
            pickBlogGalleryLauncher.launch(
                androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        AlertDialog.Builder(this)
            .setTitle(if (isEdit) "Edit Blog Article" else "New Blog Article")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val title = etTitle.text.toString().trim()
                val desc = etDesc.text.toString().trim()
                val content = etContent.text.toString().trim()
                val author = etAuthor.text.toString().trim()

                if (title.isBlank()) {
                    Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val status = blog?.status ?: 1
                viewModel.saveBlog(
                    id = blog?.id,
                    title = title,
                    description = desc,
                    content = content,
                    status = status,
                    author = if (author.isNotBlank()) author else "Admin",
                    image = blog?.image,
                    newImageFile = tempBlogImageFile
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveBitmapToTempFile(bitmap: android.graphics.Bitmap): java.io.File {
        val file = java.io.File(cacheDir, "blog_${System.currentTimeMillis()}.jpg")
        val out = java.io.FileOutputStream(file)
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
        out.flush()
        out.close()
        return file
    }

    private fun confirmDelete(blog: AdminBlogItem) {
        AlertDialog.Builder(this)
            .setTitle("Delete Blog Article")
            .setMessage("Are you sure you want to delete '${blog.title}'?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteBlog(blog.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
