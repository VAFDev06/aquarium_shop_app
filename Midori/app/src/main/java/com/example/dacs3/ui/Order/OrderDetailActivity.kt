package com.example.dacs3.ui.order

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.R
import com.example.dacs3.databinding.ActivityOrderDetailBinding
import com.example.dacs3.network.RetrofitClient
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import android.graphics.Bitmap
import android.graphics.Color
import android.view.Gravity
import com.bumptech.glide.Glide
import com.google.android.material.card.MaterialCardView
import java.io.File
import java.io.FileOutputStream

class OrderDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderDetailBinding
    private val selectedReviewImages = mutableListOf<File>()
    private var reviewImagesContainer: LinearLayout? = null

    // 1. Image picker from gallery (multiple)
    private val pickReviewGalleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
            for (uri in uris) {
                if (selectedReviewImages.size >= 5) break
                val file = getFileFromUri(uri)
                if (file != null) {
                    selectedReviewImages.add(file)
                }
            }
            refreshReviewImagesUI()
        }

    // 2. Camera photo launcher
    private val takeReviewPhotoLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
            if (bitmap != null && selectedReviewImages.size < 5) {
                val file = saveBitmapToTempFile(bitmap)
                selectedReviewImages.add(file)
                refreshReviewImagesUI()
            }
        }

    private fun saveBitmapToTempFile(bitmap: Bitmap): File {
        val file = File(cacheDir, "review_cam_${System.currentTimeMillis()}_${(100..999).random()}.jpg")
        val out = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        out.flush()
        out.close()
        return file
    }

    private fun refreshReviewImagesUI() {
        val container = reviewImagesContainer ?: return
        container.removeAllViews()
        val density = resources.displayMetrics.density

        for (file in selectedReviewImages) {
            val frame = FrameLayout(this).apply {
                val size = (72 * density).toInt()
                val margin = (6 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    setMargins(0, 0, margin, 0)
                }
            }

            val card = MaterialCardView(this).apply {
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                radius = 8 * density
                strokeWidth = (1 * density).toInt()
                strokeColor = Color.parseColor("#E0E0E0")
            }

            val iv = ImageView(this).apply {
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            Glide.with(this).load(file).into(iv)
            card.addView(iv)
            frame.addView(card)

            // Remove button
            val btnClose = ImageView(this).apply {
                val btnSize = (22 * density).toInt()
                layoutParams = FrameLayout.LayoutParams(btnSize, btnSize).apply {
                    gravity = Gravity.TOP or Gravity.END
                }
                setImageResource(R.drawable.ic_close)
                setBackgroundResource(R.drawable.bg_search_input)
                setPadding((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                setOnClickListener {
                    selectedReviewImages.remove(file)
                    refreshReviewImagesUI()
                }
            }
            frame.addView(btnClose)

            container.addView(frame)
        }
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.example.dacs3.util.LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityOrderDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarOrderDetail)
        binding.toolbarOrderDetail.setNavigationOnClickListener {
            finish()
        }

        val orderId = intent.getIntExtra("ORDER_ID", 0)
        val orderTotal = intent.getDoubleExtra("ORDER_TOTAL", 0.0)
        val orderAddress =
            intent.getStringExtra("ORDER_ADDRESS") ?: "Unknown address"
        val orderDate =
            intent.getStringExtra("ORDER_DATE") ?: "Unknown order date"
        val paymentStatus =
            intent.getStringExtra("ORDER_PAYMENT_STATUS")
        val deliveryStatus =
            intent.getStringExtra("ORDER_DELIVERY_STATUS") ?: "pending"
        val staffName = intent.getStringExtra("ORDER_STAFF_NAME")

        binding.tvDetailOrderId.text = "Order ID: #$orderId"
        binding.tvDetailDate.text = "Order date: $orderDate"
        binding.tvDetailAddress.text = orderAddress
        binding.tvDetailTotal.text =
            "${String.format("%,.0f", orderTotal)}đ"

        if (
            paymentStatus.equals("paid", ignoreCase = true) ||
            paymentStatus.equals("Đã thanh toán", ignoreCase = true)
        ) {
            binding.tvDetailPaymentStatus.text = "Payment: Paid"
            binding.tvDetailPaymentStatus.setTextColor(
                android.graphics.Color.parseColor("#4CAF50")
            )
        } else {
            binding.tvDetailPaymentStatus.text = "Payment: Unpaid (COD)"
            binding.tvDetailPaymentStatus.setTextColor(
                android.graphics.Color.parseColor("#FF9800")
            )
        }

        // Delivery Status
        val (deliveryText, deliveryColor) = when (deliveryStatus.lowercase()) {
            "pending" -> getString(R.string.label_pending) to "#B45309"
            "confirmed" -> getString(R.string.label_confirmed) to "#D97706"
            "preparing" -> getString(R.string.label_preparing) to "#1D4ED8"
            "delivering" -> getString(R.string.label_delivering) to "#6D28D9"
            "delivered_to_reception" -> getString(R.string.label_delivered_reception) to "#4338CA"
            "completed" -> getString(R.string.label_completed) to "#047857"
            "cancelled" -> getString(R.string.label_cancelled) to "#B91C1C"
            else -> deliveryStatus to "#475569"
        }
        binding.tvDetailDeliveryStatus.text = "Status: $deliveryText"
        binding.tvDetailDeliveryStatus.setTextColor(android.graphics.Color.parseColor(deliveryColor))

        if (!staffName.isNullOrBlank()) {
            binding.tvDetailStaff.text = "Staff: $staffName"
            binding.tvDetailStaff.visibility = View.VISIBLE
        } else {
            binding.tvDetailStaff.visibility = View.GONE
        }

        binding.rvOrderItems.layoutManager =
            LinearLayoutManager(this)

        fetchOrderItems(orderId, deliveryStatus)
    }

    private fun fetchOrderItems(
        orderId: Int,
        deliveryStatus: String
    ) {
        lifecycleScope.launch {
            try {
                val response =
                    RetrofitClient
                        .getInstance(this@OrderDetailActivity)
                        .getOrderItems(orderId)

                if (response.isSuccessful && response.body() != null) {

                    val itemList = response.body()!!

                    val adapter = OrderDetailAdapter(
                        itemList,
                        deliveryStatus
                    ) { productId, position ->

                        showReviewBottomSheet(
                            productId,
                            orderId,
                            position,
                            itemList
                        )
                    }

                    binding.rvOrderItems.adapter = adapter

                } else {

                    Toast.makeText(
                        this@OrderDetailActivity,
                        "Unable to load order details",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@OrderDetailActivity,
                    "Network error: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showReviewBottomSheet(
        productId: Int,
        orderId: Int,
        position: Int,
        itemList: List<com.example.dacs3.model.OrderItemDTO>
    ) {

        val bottomSheetDialog = BottomSheetDialog(this)

        val view = layoutInflater.inflate(
            R.layout.bottom_sheet_review,
            null
        )

        bottomSheetDialog.setContentView(view)

        val ratingBar =
            view.findViewById<RatingBar>(R.id.ratingBar)

        val edtComment =
            view.findViewById<EditText>(R.id.edtComment)

        val btnSubmit =
            view.findViewById<Button>(R.id.btnSubmitReview)

        val btnCamera =
            view.findViewById<View>(R.id.btnReviewCamera)

        val btnGallery =
            view.findViewById<View>(R.id.btnReviewGallery)

        reviewImagesContainer =
            view.findViewById(R.id.layoutReviewImagesContainer)

        selectedReviewImages.clear()
        refreshReviewImagesUI()

        btnCamera?.setOnClickListener {
            if (selectedReviewImages.size >= 5) {
                Toast.makeText(this, "Maximum 5 photos allowed", Toast.LENGTH_SHORT).show()
            } else {
                takeReviewPhotoLauncher.launch(null)
            }
        }

        btnGallery?.setOnClickListener {
            if (selectedReviewImages.size >= 5) {
                Toast.makeText(this, "Maximum 5 photos allowed", Toast.LENGTH_SHORT).show()
            } else {
                pickReviewGalleryLauncher.launch("image/*")
            }
        }

        btnSubmit.setOnClickListener {

            val rating = ratingBar.rating.toInt()
            val comment = edtComment.text.toString().trim()

            val pIdBody =
                productId.toString()
                    .toRequestBody("text/plain".toMediaTypeOrNull())

            val oIdBody =
                orderId.toString()
                    .toRequestBody("text/plain".toMediaTypeOrNull())

            val ratBody =
                rating.toString()
                    .toRequestBody("text/plain".toMediaTypeOrNull())

            val cmtBody =
                comment.toRequestBody(
                    "text/plain".toMediaTypeOrNull()
                )

            val imageParts = if (selectedReviewImages.isNotEmpty()) {
                selectedReviewImages.map { file ->
                    val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                    MultipartBody.Part.createFormData("images", file.name, requestFile)
                }
            } else {
                null
            }

            btnSubmit.isEnabled = false
            btnSubmit.text = "Submitting..."

            lifecycleScope.launch {

                try {

                    val response =
                        RetrofitClient
                            .getInstance(this@OrderDetailActivity)
                            .addReview(
                                pIdBody,
                                oIdBody,
                                ratBody,
                                cmtBody,
                                imageParts
                            )

                    if (response.isSuccessful) {

                        Toast.makeText(
                            this@OrderDetailActivity,
                            "Thank you for your review!",
                            Toast.LENGTH_SHORT
                        ).show()

                        bottomSheetDialog.dismiss()

                        // Lock review button immediately
                        itemList[position].isReviewed = true

                        binding.rvOrderItems.adapter
                            ?.notifyItemChanged(position)

                    } else {

                        val errMsg = response.errorBody()?.string() ?: "Failed to submit, please try again!"
                        Toast.makeText(
                            this@OrderDetailActivity,
                            errMsg,
                            Toast.LENGTH_SHORT
                        ).show()

                        btnSubmit.isEnabled = true
                        btnSubmit.text = "Submit review"
                    }

                } catch (e: Exception) {

                    Toast.makeText(
                        this@OrderDetailActivity,
                        "Connection error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()

                    btnSubmit.isEnabled = true
                    btnSubmit.text = "Submit review"
                }
            }
        }

        bottomSheetDialog.show()
    }

    private fun getFileFromUri(uri: Uri): File? {

        val file = File(
            cacheDir,
            "temp_review_image_${System.currentTimeMillis()}.jpg"
        )

        return try {

            val inputStream =
                contentResolver.openInputStream(uri)

            val outputStream =
                FileOutputStream(file)

            inputStream?.copyTo(outputStream)

            inputStream?.close()
            outputStream.close()

            file

        } catch (e: Exception) {

            null
        }
    }
}