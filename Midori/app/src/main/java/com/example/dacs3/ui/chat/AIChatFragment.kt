package com.example.dacs3.ui.chat

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.dacs3.BuildConfig
import com.example.dacs3.R
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.adapter.AIChatAdapter
import com.example.dacs3.databinding.FragmentAIChatBinding
import com.example.dacs3.model.productDetailDTO
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.AIChatRepository
import com.example.dacs3.viewmodel.AIChatViewModel
import com.example.dacs3.viewmodel.AIChatViewModelFactory
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.util.Locale

class AIChatFragment : BottomSheetDialogFragment() {

    private var _binding: FragmentAIChatBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: AIChatViewModel
    private lateinit var aiChatAdapter: AIChatAdapter

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            showImagePreviewDialog(bitmap)
        }
    }

    private val pickGalleryLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                val bitmap = requireContext().contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                }
                if (bitmap != null) {
                    showImagePreviewDialog(bitmap)
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Failed to load image from gallery", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAIChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dialog?.setOnShowListener { dialogInterface ->
            val bottomSheetDialog = dialogInterface as BottomSheetDialog
            val bottomSheet = bottomSheetDialog.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheet?.let {
                val displayMetrics = resources.displayMetrics
                val height = (displayMetrics.heightPixels * 0.9).toInt()
                it.layoutParams.height = height
                it.requestLayout()
                val behavior = BottomSheetBehavior.from(it)
                behavior.peekHeight = height
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
                it.setBackgroundResource(android.R.color.transparent)
            }
        }

        setupViewModel()
        setupRecyclerView()
        setupActions()
    }

    private fun setupViewModel() {
        val apiService = RetrofitClient.getInstance(requireContext())
        val repository = AIChatRepository(apiService)
        viewModel = ViewModelProvider(this, AIChatViewModelFactory(repository))[AIChatViewModel::class.java]

        val tokenManager = TokenManager(requireContext())
        viewModel.currentLanguage = tokenManager.getLanguage()

        viewModel.messages.observe(viewLifecycleOwner) { messageList ->
            aiChatAdapter.submitList(messageList.toList()) {
                if (_binding != null && messageList.isNotEmpty()) {
                    binding.rvChatMessages.scrollToPosition(messageList.size - 1)
                }
            }
        }
    }

    private fun setupRecyclerView() {
        aiChatAdapter = AIChatAdapter()
        binding.rvChatMessages.apply {
            adapter = aiChatAdapter
            layoutManager = LinearLayoutManager(requireContext()).apply { stackFromEnd = true }
        }
    }

    private fun setupActions() {
        binding.btnClose.setOnClickListener { dismiss() }

        binding.btnSend.setOnClickListener {
            val msg = binding.etMessageInput.text.toString().trim()
            if (msg.isNotEmpty()) {
                viewModel.sendMessage(msg)
                binding.etMessageInput.text.clear()
            }
        }

        binding.btnCameraScan.setOnClickListener {
            showImageSourceDialog()
        }
    }

    private fun showImageSourceDialog() {
        val options = arrayOf("📷 Take Photo", "🖼️ Choose from Gallery")
        AlertDialog.Builder(requireContext())
            .setTitle("Search by Image")
            .setItems(options) { dialog, which ->
                dialog.dismiss()
                when (which) {
                    0 -> takePictureLauncher.launch(null)
                    1 -> pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showImagePreviewDialog(bitmap: Bitmap) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_ai_image_preview, null)
        val ivPreview = dialogView.findViewById<ImageView>(R.id.ivPreviewPhoto)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancelPreview)
        val btnScan = dialogView.findViewById<Button>(R.id.btnConfirmScan)

        ivPreview.setImageBitmap(bitmap)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnScan.setOnClickListener {
            dialog.dismiss()
            processImageForRecognition(bitmap)
        }

        dialog.show()
    }

    private fun processImageForRecognition(bitmap: Bitmap) {
        binding.layoutAIScanning.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                val byteArray = stream.toByteArray()
                val requestBody = byteArray.toRequestBody("image/jpeg".toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("image", "camera_scan.jpg", requestBody)

                val response = RetrofitClient.getInstance(requireContext()).recognizeProductImage(part)
                if (_binding == null || !isAdded) return@launch
                binding.layoutAIScanning.visibility = View.GONE

                if (response.isSuccessful && response.body() != null) {
                    val result = response.body()!!
                    val products = result.products
                    if (result.success && !products.isNullOrEmpty()) {
                        val product = products[0]
                        showAiProductResultDialog(product)
                    } else {
                        Toast.makeText(
                            requireContext(),
                            result.message ?: getString(R.string.msg_no_product_found),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.msg_no_product_found),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _binding?.layoutAIScanning?.visibility = View.GONE
                if (isAdded) {
                    Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showAiProductResultDialog(product: productDetailDTO) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_ai_product_result, null)
        val ivProduct = dialogView.findViewById<ImageView>(R.id.ivAiProductImage)
        val tvName = dialogView.findViewById<TextView>(R.id.tvAiProductName)
        val tvPrice = dialogView.findViewById<TextView>(R.id.tvAiProductPrice)
        val tvStock = dialogView.findViewById<TextView>(R.id.tvAiProductStock)
        val tvDesc = dialogView.findViewById<TextView>(R.id.tvAiProductDesc)
        val btnClose = dialogView.findViewById<Button>(R.id.btnCancelAiResult)
        val btnView = dialogView.findViewById<Button>(R.id.btnViewAiProduct)

        tvName.text = product.name
        val currencyFormat = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))
        tvPrice.text = currencyFormat.format(product.price)
        tvStock.text = "In Stock: ${product.quantity}"
        tvDesc.text = product.description ?: "High-quality resort product."

        val imageUrl = if (!product.imgages.isNullOrEmpty()) {
            val firstImg = product.imgages[0]
            if (firstImg.startsWith("http")) firstImg else "${BuildConfig.UPLOAD_BASE_URL}$firstImg"
        } else null

        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.logomidori)
            .error(R.drawable.logomidori)
            .into(ivProduct)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        btnClose.setOnClickListener { dialog.dismiss() }
        btnView.setOnClickListener {
            dialog.dismiss()
            val bundle = Bundle().apply {
                putInt("productId", product.productId)
            }
            findNavController().navigate(
                R.id.action_AIChatFragment_to_productDetailFragment,
                bundle
            )
            dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}