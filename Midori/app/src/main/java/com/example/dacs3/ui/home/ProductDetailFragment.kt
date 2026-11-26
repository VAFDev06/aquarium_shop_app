package com.example.dacs3.ui.home

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.CompositePageTransformer
import androidx.viewpager2.widget.MarginPageTransformer
import androidx.viewpager2.widget.ViewPager2
import com.example.dacs3.R
import com.example.dacs3.adapter.ProductImageSliderAdapter
import com.example.dacs3.adapter.ReviewAdapter
import com.example.dacs3.databinding.FragmentProductDetailBinding
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.ProductDetailRepository
import com.example.dacs3.viewmodel.ProductDetailViewModel
import com.example.dacs3.viewmodel.ProductDetailViewModelFactory
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class ProductDetailFragment : Fragment() {

    private var _binding: FragmentProductDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewmodel: ProductDetailViewModel
    private lateinit var reviewAdapter: ReviewAdapter

    private var productId: Int = -1
    private var maxStock: Int = 1
    private var currentQuantity: Int = 1
    private var isBuyNow: Boolean = false

    private val sliderHandler = Handler(Looper.getMainLooper())
    private lateinit var sliderRunnable: Runnable

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {

        _binding = FragmentProductDetailBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        productId = arguments?.getInt("productId") ?: -1

        if (productId != -1) {

            setupViewModel()
            setupRecyclerView()
            setupObservers()
            setupTopBar()
            setupBottomActionBar()

            viewmodel.fetchProductData(productId)

        } else {

            Toast.makeText(
                requireContext(),
                "Product not found",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setupViewModel() {

        val apiService = RetrofitClient.getInstance(requireContext())

        val repository = ProductDetailRepository(apiService)

        val factory = ProductDetailViewModelFactory(repository)

        viewmodel = ViewModelProvider(this, factory)
            .get(ProductDetailViewModel::class.java)
    }

    private fun setupRecyclerView() {

        reviewAdapter = ReviewAdapter()

        binding.layoutReviews.rvPreviewReviews.apply {

            adapter = reviewAdapter

            layoutManager = LinearLayoutManager(
                requireContext()
            )

            isNestedScrollingEnabled = false
        }

        binding.layoutReviews.btnViewAllReviews.setOnClickListener {

            val bundle = Bundle().apply {
                putInt("productId", productId)
            }

            findNavController().navigate(
                R.id.action_productDetailFragment_to_allReviewsFragment,
                bundle
            )
        }
    }

    private fun setupObservers() {

        viewmodel.productDetail.observe(viewLifecycleOwner) { product ->

            product?.let {

                maxStock = it.quantity

                if (!it.imgages.isNullOrEmpty()) {
                    setupImageSlider(it.imgages)
                }

                // Product price
                val format = NumberFormat.getCurrencyInstance(
                    Locale("vi", "VN")
                )

                binding.layoutInfo.tvPrice.text =
                    format.format(it.price)

                // Sold quantity
                binding.layoutInfo.tvSold.text =
                    "Sold ${it.total_ProductQuantity}"

                // Product name
                binding.layoutInfo.tvProductName.text =
                    it.name

                // Category
                binding.layoutInfo.chipCategory.text =
                    it.categorieName

                // Stock status
                if (it.quantity > 0) {
                    binding.layoutInfo.tvStatus.text =
                        "Status: In stock (${it.quantity})"
                    binding.layoutInfo.tvStatus.setTextColor(
                        android.graphics.Color.parseColor("#1976D2")
                    )
                    binding.tvAvailableStock.text = "Available: ${it.quantity}"
                } else {
                    binding.layoutInfo.tvStatus.text =
                        "Status: Out of stock"
                    binding.layoutInfo.tvStatus.setTextColor(
                        android.graphics.Color.parseColor("#D32F2F")
                    )
                    binding.tvAvailableStock.text = "Available: 0"
                }

                // Product description
                binding.layoutDescription.tvDescription.text =
                    it.description

                // Rating
                binding.layoutReviews.tvAvgRating.text =
                    "⭐ ${it.averageRating}/5"

                binding.layoutReviews.tvTotalReviews.text =
                    "(${it.totalReviews} reviews)"
            }
        }

        viewmodel.review.observe(viewLifecycleOwner) { reviews ->
            reviews?.let {
                val previewList = it
                    .filterNotNull()
                    .take(3)

                reviewAdapter.submitList(previewList)

                if (it.isEmpty()) {
                    binding.layoutReviews.btnViewAllReviews.visibility =
                        View.GONE
                } else {
                    binding.layoutReviews.btnViewAllReviews.visibility =
                        View.VISIBLE
                }
            }
        }

        viewmodel.addToCartResult.observe(viewLifecycleOwner) { result ->
            binding.btnAddToCart.isEnabled = true
            binding.btnBuyNow.isEnabled = true

            result.fold(
                onSuccess = { msg ->
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    if (isBuyNow) {
                        isBuyNow = false
                        val intent = android.content.Intent(
                            requireContext(),
                            com.example.dacs3.ui.cart.CartActivity::class.java
                        )
                        startActivity(intent)
                    }
                },
                onFailure = { err ->
                    isBuyNow = false
                    Toast.makeText(
                        requireContext(),
                        err.message ?: "Failed to add to cart!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }

        viewmodel.cartCount.observe(viewLifecycleOwner) { count ->
            if (count > 0) {
                binding.layoutInfo.tvCartBadgeDetail.visibility = View.VISIBLE
                binding.layoutInfo.tvCartBadgeDetail.text = count.toString()
            } else {
                binding.layoutInfo.tvCartBadgeDetail.visibility = View.GONE
            }
        }

        viewmodel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            Toast.makeText(
                requireContext(),
                errorMessage,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setupTopBar() {

        binding.layoutInfo.btnBack.setOnClickListener {

            findNavController().popBackStack()
        }

        binding.layoutInfo.btnCart.setOnClickListener {

            val intent = android.content.Intent(
                requireContext(),
                com.example.dacs3.ui.cart.CartActivity::class.java
            )

            startActivity(intent)
        }
    }

    private fun setupBottomActionBar() {
        // Direct quantity input validation
        binding.etCurrentQuantity.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val inputStr = binding.etCurrentQuantity.text.toString().trim()
                val parsed = inputStr.toIntOrNull()
                if (parsed == null || parsed < 1) {
                    Toast.makeText(requireContext(), "Please enter a valid quantity.", Toast.LENGTH_SHORT).show()
                    currentQuantity = 1
                    binding.etCurrentQuantity.setText("1")
                } else if (parsed > maxStock) {
                    Toast.makeText(requireContext(), "Only $maxStock items are available.", Toast.LENGTH_SHORT).show()
                    currentQuantity = if (maxStock > 0) maxStock else 1
                    binding.etCurrentQuantity.setText(currentQuantity.toString())
                } else {
                    currentQuantity = parsed
                }
            }
        }

        // Decrease quantity
        binding.btnDecreaseQty.setOnClickListener {
            val parsed = binding.etCurrentQuantity.text.toString().trim().toIntOrNull() ?: currentQuantity
            currentQuantity = parsed
            if (currentQuantity > 1) {
                currentQuantity--
                binding.etCurrentQuantity.setText(currentQuantity.toString())
            }
        }

        // Increase quantity
        binding.btnIncreaseQty.setOnClickListener {
            val parsed = binding.etCurrentQuantity.text.toString().trim().toIntOrNull() ?: currentQuantity
            currentQuantity = parsed
            if (currentQuantity < maxStock) {
                currentQuantity++
                binding.etCurrentQuantity.setText(currentQuantity.toString())
            } else {
                Toast.makeText(
                    requireContext(),
                    "Only $maxStock items are available.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // Add to cart
        binding.btnAddToCart.setOnClickListener {
            val parsed = binding.etCurrentQuantity.text.toString().trim().toIntOrNull()
            if (parsed == null || parsed < 1) {
                Toast.makeText(requireContext(), "Please enter a valid quantity.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (parsed > maxStock) {
                Toast.makeText(requireContext(), "Only $maxStock items are available.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            currentQuantity = parsed
            isBuyNow = false
            binding.btnAddToCart.isEnabled = false
            viewmodel.addToCart(productId, currentQuantity)
        }

        // Buy now
        binding.btnBuyNow.setOnClickListener {
            val parsed = binding.etCurrentQuantity.text.toString().trim().toIntOrNull()
            if (parsed == null || parsed < 1) {
                Toast.makeText(requireContext(), "Please enter a valid quantity.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (parsed > maxStock) {
                Toast.makeText(requireContext(), "Only $maxStock items are available.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            currentQuantity = parsed
            isBuyNow = true
            binding.btnBuyNow.isEnabled = false
            viewmodel.addToCart(productId, currentQuantity)
        }
    }

    private fun setupImageSlider(imageUrls: List<String>) {

        val viewPager =
            binding.layoutInfo.viewPagerProductImages

        val adapter =
            ProductImageSliderAdapter(imageUrls)

        viewPager.adapter = adapter

        // Slider settings
        viewPager.clipToPadding = false
        viewPager.clipChildren = false
        viewPager.offscreenPageLimit = 3

        viewPager.getChildAt(0).overScrollMode =
            RecyclerView.OVER_SCROLL_NEVER

        val compositePageTransformer =
            CompositePageTransformer()

        compositePageTransformer.addTransformer(
            MarginPageTransformer(40)
        )

        compositePageTransformer.addTransformer { page, position ->

            val r = 1 - abs(position)

            page.scaleY =
                0.85f + r * 0.15f
        }

        viewPager.setPageTransformer(
            compositePageTransformer
        )

        // Auto slider
        sliderRunnable = Runnable {

            val currentItem =
                viewPager.currentItem

            val totalItems =
                adapter.itemCount

            if (currentItem == totalItems - 1) {

                viewPager.currentItem = 0

            } else {

                viewPager.currentItem =
                    currentItem + 1
            }
        }

        viewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {

                override fun onPageSelected(position: Int) {

                    super.onPageSelected(position)

                    sliderHandler.removeCallbacks(
                        sliderRunnable
                    )

                    sliderHandler.postDelayed(
                        sliderRunnable,
                        3000
                    )
                }
            }
        )
    }

    override fun onResume() {

        super.onResume()

        requireActivity()
            .findViewById<View>(R.id.bottomNavigation)
            ?.visibility = View.GONE

        if (::viewmodel.isInitialized) {
            viewmodel.fetchCartCount()
        }

        // Continue image slider
        if (::sliderRunnable.isInitialized) {

            sliderHandler.postDelayed(
                sliderRunnable,
                3000
            )
        }
    }

    override fun onPause() {

        super.onPause()

        requireActivity()
            .findViewById<View>(R.id.bottomNavigation)
            ?.visibility = View.VISIBLE

        // Stop image slider
        if (::sliderRunnable.isInitialized) {

            sliderHandler.removeCallbacks(
                sliderRunnable
            )
        }
    }

    override fun onDestroyView() {

        super.onDestroyView()

        _binding = null

        if (::sliderRunnable.isInitialized) {
            sliderHandler.removeCallbacks(
                sliderRunnable
            )
        }
    }
}