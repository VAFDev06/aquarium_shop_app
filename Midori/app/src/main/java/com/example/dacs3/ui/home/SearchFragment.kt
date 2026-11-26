    package com.example.dacs3.ui.home

    import android.content.Context
    import android.os.Bundle
    import android.view.LayoutInflater
    import android.view.View
    import android.view.ViewGroup
    import android.view.inputmethod.InputMethodManager
    import android.widget.Button
    import android.widget.EditText
    import android.widget.Toast
    import androidx.core.view.ViewCompat
    import androidx.core.view.WindowInsetsCompat
    import androidx.core.widget.doOnTextChanged
    import androidx.fragment.app.Fragment
    import androidx.lifecycle.ViewModelProvider
    import androidx.navigation.fragment.findNavController
    import com.example.dacs3.R
    import com.example.dacs3.adapter.ProductHomeAdapter
    import com.example.dacs3.databinding.FragmentSearchBinding
    import com.example.dacs3.network.RetrofitClient
    import com.example.dacs3.repository.ProductRepository
    import com.example.dacs3.viewmodel.HomeViewModel
    import com.example.dacs3.viewmodel.HomeViewModelFactory
    import com.google.android.material.bottomsheet.BottomSheetDialog

    class SearchFragment : Fragment() {

        private var _binding: FragmentSearchBinding? = null
        private val binding get() = _binding!!

        private lateinit var searchAdapter: ProductHomeAdapter
        private lateinit var viewModel: HomeViewModel

        override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
            _binding = FragmentSearchBinding.inflate(inflater, container, false)
            return binding.root
        }

        override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
            super.onViewCreated(view, savedInstanceState)

            ViewCompat.setOnApplyWindowInsetsListener(binding.layoutTopBar) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(
                    v.paddingLeft,
                    systemBars.top,
                    v.paddingRight,
                    v.paddingBottom
                )
                insets
            }

            setupRecyclerView()
            setupViewModel()
            setupTopBarActions()
            setupFilterPanel()

            binding.etSearchInput.requestFocus()
            showKeyboard(binding.etSearchInput)
        }

        private fun setupRecyclerView() {
            searchAdapter = ProductHomeAdapter { clickedProductId ->
                val bundle = Bundle().apply { putInt("productId", clickedProductId) }
                findNavController().navigate(R.id.action_searchFragment_to_productDetailFragment, bundle)

                hideKeyboard(binding.etSearchInput)
            }
            binding.rvSearchResults.adapter = searchAdapter
        }

        private fun setupViewModel() {
            val repository = ProductRepository(RetrofitClient.getInstance(requireContext()))
            viewModel = ViewModelProvider(this, HomeViewModelFactory(repository))[HomeViewModel::class.java]

            viewModel.products.observe(viewLifecycleOwner) { productList ->
                searchAdapter.submitList(productList)

                if (productList.isEmpty() && binding.etSearchInput.text.isNotEmpty()) {
                    binding.tvNoResult.visibility = View.VISIBLE
                    binding.rvSearchResults.visibility = View.GONE
                } else {
                    binding.tvNoResult.visibility = View.GONE
                    binding.rvSearchResults.visibility = View.VISIBLE
                }
            }


            val queryFromHome = arguments?.getString("SEARCH_QUERY") ?: ""

            if (queryFromHome.isNotEmpty()) {
                binding.etSearchInput.setText(queryFromHome)
                binding.etSearchInput.setSelection(queryFromHome.length)

                viewModel.currentSearchQuery = queryFromHome
            }


            viewModel.fetchProducts()
        }

        private fun setupTopBarActions() {
            binding.btnBack.setOnClickListener {
                hideKeyboard(binding.etSearchInput)
                findNavController().popBackStack()
            }

            binding.etSearchInput.doOnTextChanged { text, _, _, _ ->
                val query = text?.toString()?.trim() ?: ""


                binding.ivClearText.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE

                viewModel.searchProducts(query)
            }

            binding.ivClearText.setOnClickListener {
                binding.etSearchInput.text.clear()
                showKeyboard(binding.etSearchInput)
            }
        }

        private fun showKeyboard(view: View) {
            val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
        }

        private fun hideKeyboard(view: View) {
            val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(view.windowToken, 0)
        }

        private fun setupFilterPanel(){
            binding.btnFilter.setOnClickListener {
                hideKeyboard(binding.etSearchInput)

                val bottomSheet = BottomSheetDialog(requireContext())
                val view = layoutInflater.inflate(R.layout.layout_filter, null)
                bottomSheet.setContentView(view)

                val etMinRating = view.findViewById<EditText>(R.id.etMinRating)
                val etMaxRating = view.findViewById<EditText>(R.id.etMaxRating)
                val etMinPrice = view.findViewById<EditText>(R.id.etMinPrice)
                val etMaxPrice = view.findViewById<EditText>(R.id.etMaxPrice)
                val btnApply = view.findViewById<Button>(R.id.btnApplyFilter)

                if (viewModel.minRating > 0.0) etMinRating.setText(viewModel.minRating.toString())
                if (viewModel.maxRating < 5.0) etMaxRating.setText(viewModel.maxRating.toString())
                if (viewModel.minPrice > 0) etMinPrice.setText(viewModel.minPrice.toString())
                if (viewModel.maxPrice < Int.MAX_VALUE) etMaxPrice.setText(viewModel.maxPrice.toString())

                btnApply.setOnClickListener {
                    val minR = etMinRating.text.toString().toDoubleOrNull() ?: 0.0
                    val maxR = etMaxRating.text.toString().toDoubleOrNull() ?: 5.0
                    val minP = etMinPrice.text.toString().toIntOrNull() ?: 0
                    val maxP = etMaxPrice.text.toString().toIntOrNull() ?: Int.MAX_VALUE

                    viewModel.applyAdvancedFilters(minR, maxR, minP, maxP)
                    bottomSheet.dismiss()
                }
                bottomSheet.show()
            }
        }

        override fun onDestroyView() {
            super.onDestroyView()
            _binding = null
        }
    }