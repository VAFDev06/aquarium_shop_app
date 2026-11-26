package com.example.dacs3.ui.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.adapter.AdminProductAdapter
import com.example.dacs3.databinding.ActivityAdminProductManagementBinding
import com.example.dacs3.model.AdminCategoryItem
import com.example.dacs3.model.AdminProductItem
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.AdminRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.util.UiState
import com.example.dacs3.viewmodel.AdminProductViewModel
import com.example.dacs3.viewmodel.AdminProductViewModelFactory
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import java.io.File
import java.io.FileOutputStream

class AdminProductManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminProductManagementBinding
    private lateinit var viewModel: AdminProductViewModel
    private lateinit var adapter: AdminProductAdapter

    private var categories: List<AdminCategoryItem> = emptyList()
    private val currentDialogImageList = mutableListOf<ProductImageEntry>()
    private var currentImagesContainer: LinearLayout? = null

    data class ProductImageEntry(
        var existingUrl: String? = null,
        var localFile: File? = null,
        var bitmap: Bitmap? = null
    )

    private val takePhotoLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            if (currentDialogImageList.size < 4) {
                val file = saveBitmapToTempFile(bitmap)
                currentDialogImageList.add(ProductImageEntry(localFile = file, bitmap = bitmap))
                refreshDialogImagesContainer()
            } else {
                Toast.makeText(this, "Maximum 4 images allowed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val pickGalleryMultipleLauncher = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
        if (!uris.isNullOrEmpty()) {
            for (uri in uris) {
                if (currentDialogImageList.size >= 4) break
                try {
                    val inputStream = contentResolver.openInputStream(uri)
                    val bitmap = BitmapFactory.decodeStream(inputStream)
                    if (bitmap != null) {
                        val file = saveBitmapToTempFile(bitmap)
                        currentDialogImageList.add(ProductImageEntry(localFile = file, bitmap = bitmap))
                    }
                } catch (e: Exception) {
                    // ignore
                }
            }
            refreshDialogImagesContainer()
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminProductManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val apiService = RetrofitClient.getInstance(this)
        val repository = AdminRepository(apiService)
        val factory = AdminProductViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[AdminProductViewModel::class.java]

        val tokenManager = com.example.dacs3.Token.TokenManager(this)
        val role = tokenManager.getUserRole().lowercase().trim()
        val isStaff = (role == "2" || role == "staff" || role == "role_staff")
        if (isStaff) {
            binding.fabAddProduct.visibility = View.GONE
        } else {
            binding.fabAddProduct.visibility = View.VISIBLE
        }

        setupToolbar()
        setupRecyclerView(isStaff)
        setupListeners(isStaff)
        observeViewModel()

        viewModel.loadCategories()
        viewModel.loadProducts()
    }

    private fun setupToolbar() {
        binding.toolbarAdminProduct.setNavigationOnClickListener { finish() }
    }

    private fun setupRecyclerView(isStaff: Boolean) {
        adapter = AdminProductAdapter(
            products = emptyList(),
            onEditClick = { product -> showAddEditProductDialog(product) },
            onDeleteClick = if (isStaff) null else { product -> showDeleteConfirmDialog(product) }
        )
        binding.rvAdminProducts.layoutManager = LinearLayoutManager(this)
        binding.rvAdminProducts.adapter = adapter
    }

    private fun setupListeners(isStaff: Boolean) {
        binding.swipeRefreshAdminProducts.setOnRefreshListener {
            viewModel.loadProducts()
        }

        if (!isStaff) {
            binding.fabAddProduct.setOnClickListener {
                showAddEditProductDialog(null)
            }
        }
    }

    private fun observeViewModel() {
        viewModel.categoriesState.observe(this) { state ->
            if (state is UiState.Success) {
                categories = state.data
            }
        }

        viewModel.productsState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    if (!binding.swipeRefreshAdminProducts.isRefreshing) {
                        binding.pbAdminProducts.visibility = View.VISIBLE
                    }
                    binding.tvEmptyAdminProducts.visibility = View.GONE
                }
                is UiState.Success -> {
                    binding.pbAdminProducts.visibility = View.GONE
                    binding.swipeRefreshAdminProducts.isRefreshing = false
                    val list = state.data
                    adapter.updateList(list)
                    if (list.isEmpty()) {
                        binding.tvEmptyAdminProducts.visibility = View.VISIBLE
                    } else {
                        binding.tvEmptyAdminProducts.visibility = View.GONE
                    }
                }
                is UiState.Error -> {
                    binding.pbAdminProducts.visibility = View.GONE
                    binding.swipeRefreshAdminProducts.isRefreshing = false
                    Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
                }
                UiState.Idle -> {}
            }
        }

        viewModel.actionState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.pbAdminProducts.visibility = View.VISIBLE
                }
                is UiState.Success -> {
                    binding.pbAdminProducts.visibility = View.GONE
                    Toast.makeText(this, state.data, Toast.LENGTH_SHORT).show()
                }
                is UiState.Error -> {
                    binding.pbAdminProducts.visibility = View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
                }
                UiState.Idle -> {}
            }
        }
    }

    private fun showAddEditProductDialog(product: AdminProductItem?) {
        currentDialogImageList.clear()
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_product, null)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogProductTitle)
        val containerImages = dialogView.findViewById<LinearLayout>(R.id.layoutProductImagesContainer)
        val btnTakePhoto = dialogView.findViewById<Button>(R.id.btnProductTakePhoto)
        val btnPickGallery = dialogView.findViewById<Button>(R.id.btnProductPickGallery)
        val etName = dialogView.findViewById<TextInputEditText>(R.id.etProductName)
        val spCategory = dialogView.findViewById<Spinner>(R.id.spProductCategory)
        val etPrice = dialogView.findViewById<TextInputEditText>(R.id.etProductPrice)
        val etStock = dialogView.findViewById<TextInputEditText>(R.id.etProductStock)
        val etDesc = dialogView.findViewById<TextInputEditText>(R.id.etProductDescription)
        val switchStatus = dialogView.findViewById<MaterialSwitch>(R.id.switchProductStatus)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancelProduct)
        val btnSave = dialogView.findViewById<Button>(R.id.btnSaveProduct)

        currentImagesContainer = containerImages

        // Setup category spinner
        val categoryNames = categories.map { it.name }
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categoryNames)
        spCategory.adapter = spinnerAdapter

        if (product != null) {
            tvTitle.text = "Edit Product #${product.id}"
            etName.setText(product.name)
            etPrice.setText(product.price.toString())
            etStock.setText(product.quantity.toString())
            etDesc.setText(product.description ?: "")
            switchStatus.isChecked = (product.status == 1)

            val catIndex = categories.indexOfFirst { it.id == product.categoryId }
            if (catIndex >= 0) spCategory.setSelection(catIndex)

            // Populate existing images (up to 4)
            if (!product.images.isNullOrEmpty()) {
                product.images.take(4).forEach { img ->
                    if (img.isNotBlank()) {
                        currentDialogImageList.add(ProductImageEntry(existingUrl = img))
                    }
                }
            } else if (!product.image.isNullOrBlank()) {
                currentDialogImageList.add(ProductImageEntry(existingUrl = product.image))
            }
        } else {
            tvTitle.text = "Add New Product"
            switchStatus.isChecked = true
        }

        refreshDialogImagesContainer()

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        btnTakePhoto.setOnClickListener {
            if (currentDialogImageList.size >= 4) {
                Toast.makeText(this, "Maximum 4 images allowed", Toast.LENGTH_SHORT).show()
            } else {
                takePhotoLauncher.launch(null)
            }
        }

        btnPickGallery.setOnClickListener {
            if (currentDialogImageList.size >= 4) {
                Toast.makeText(this, "Maximum 4 images allowed", Toast.LENGTH_SHORT).show()
            } else {
                pickGalleryMultipleLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val priceStr = etPrice.text.toString().trim()
            val stockStr = etStock.text.toString().trim()
            val desc = etDesc.text.toString().trim()
            val status = if (switchStatus.isChecked) 1 else 0

            if (name.isEmpty()) {
                Toast.makeText(this, "Product name is required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val price = priceStr.toDoubleOrNull()
            if (price == null || price < 0) {
                Toast.makeText(this, "Please enter a valid price >= 0", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val stock = stockStr.toIntOrNull()
            if (stock == null || stock < 0) {
                Toast.makeText(this, "Please enter a valid stock quantity >= 0", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedCategoryPos = spCategory.selectedItemPosition
            val categoryId = if (selectedCategoryPos in categories.indices) categories[selectedCategoryPos].id else 1

            val newFiles = currentDialogImageList.mapNotNull { it.localFile }
            val existingUrls = currentDialogImageList.mapNotNull { if (it.localFile == null) it.existingUrl else null }

            viewModel.saveProduct(
                id = product?.id,
                name = name,
                description = desc,
                price = price,
                quantity = stock,
                categoryId = categoryId,
                status = status,
                imageFiles = if (newFiles.isNotEmpty()) newFiles else null,
                existingImageUrls = if (existingUrls.isNotEmpty()) existingUrls else null
            )

            dialog.dismiss()
        }

        dialog.show()
    }

    private fun refreshDialogImagesContainer() {
        val container = currentImagesContainer ?: return
        container.removeAllViews()

        val density = resources.displayMetrics.density
        val sizePx = (76 * density).toInt()
        val marginPx = (8 * density).toInt()

        for ((index, item) in currentDialogImageList.withIndex()) {
            val itemFrame = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                    setMargins(0, 0, marginPx, 0)
                }
            }

            val iv = com.google.android.material.imageview.ShapeableImageView(this).apply {
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                scaleType = ImageView.ScaleType.CENTER_CROP
                shapeAppearanceModel = shapeAppearanceModel.toBuilder()
                    .setAllCornerSizes(10 * density)
                    .build()
                setBackgroundColor(android.graphics.Color.parseColor("#F1F5F9"))
            }

            if (item.bitmap != null) {
                iv.setImageBitmap(item.bitmap)
            } else if (item.localFile != null) {
                Glide.with(this).load(item.localFile).into(iv)
            } else if (!item.existingUrl.isNullOrEmpty()) {
                val fullUrl = if (item.existingUrl!!.startsWith("http")) item.existingUrl else "${com.example.dacs3.BuildConfig.UPLOAD_BASE_URL}${item.existingUrl}"
                Glide.with(this).load(fullUrl).placeholder(R.drawable.logomidori).into(iv)
            }

            itemFrame.addView(iv)

            // Remove (X) button
            val btnRemove = TextView(this).apply {
                val btnSizePx = (22 * density).toInt()
                layoutParams = FrameLayout.LayoutParams(btnSizePx, btnSizePx).apply {
                    gravity = android.view.Gravity.TOP or android.view.Gravity.END
                    setMargins(0, 2, 2, 0)
                }
                text = "✕"
                setTextColor(android.graphics.Color.WHITE)
                textSize = 11f
                gravity = android.view.Gravity.CENTER
                setBackgroundResource(R.drawable.bg_badge_red)
                setOnClickListener {
                    currentDialogImageList.removeAt(index)
                    refreshDialogImagesContainer()
                }
            }
            itemFrame.addView(btnRemove)

            container.addView(itemFrame)
        }

        // If fewer than 4 images, show placeholder slot
        if (currentDialogImageList.size < 4) {
            val addSlot = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                    setMargins(0, 0, marginPx, 0)
                }
                setBackgroundResource(R.drawable.bg_border_gray)
                setOnClickListener {
                    showImageSourceOptions()
                }
            }

            val tvAdd = TextView(this).apply {
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                text = "+ Add\n(${currentDialogImageList.size}/4)"
                gravity = android.view.Gravity.CENTER
                setTextColor(android.graphics.Color.parseColor("#64748B"))
                textSize = 11f
                textAlignment = View.TEXT_ALIGNMENT_CENTER
            }
            addSlot.addView(tvAdd)
            container.addView(addSlot)
        }
    }

    private fun showImageSourceOptions() {
        val options = arrayOf("📷 Take Photo", "🖼️ Choose from Gallery")
        AlertDialog.Builder(this)
            .setTitle("Add Product Image (${currentDialogImageList.size}/4)")
            .setItems(options) { dialog, which ->
                dialog.dismiss()
                when (which) {
                    0 -> takePhotoLauncher.launch(null)
                    1 -> pickGalleryMultipleLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteConfirmDialog(product: AdminProductItem) {
        AlertDialog.Builder(this)
            .setTitle("Delete Product")
            .setMessage("Are you sure you want to delete '${product.name}'? If the product is referenced in existing guest orders, it will be deactivated instead of deleted.")
            .setPositiveButton("Delete") { dialog, _ ->
                dialog.dismiss()
                viewModel.deleteProduct(product.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveBitmapToTempFile(bitmap: Bitmap): File {
        val file = File(cacheDir, "product_${System.currentTimeMillis()}.jpg")
        val out = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        out.flush()
        out.close()
        return file
    }
}
