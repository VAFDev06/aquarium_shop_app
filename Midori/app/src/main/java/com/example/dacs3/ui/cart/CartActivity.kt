package com.example.dacs3.ui.cart

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.adapter.CartAdapter
import com.example.dacs3.databinding.ActivityCartBinding
import com.example.dacs3.model.CartItemDTO
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.ui.checkout.CheckoutActivity
import kotlinx.coroutines.launch

class CartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCartBinding
    private lateinit var cartAdapter: CartAdapter
    private var cartList = mutableListOf<CartItemDTO>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarCart)
        binding.toolbarCart.setNavigationOnClickListener { finish() }

        binding.rvCart.layoutManager = LinearLayoutManager(this)

        binding.cbSelectAll.setOnCheckedChangeListener { _, isChecked ->
            cartList.forEach { it.isSelected = isChecked }

            if (::cartAdapter.isInitialized) {
                cartAdapter.notifyDataSetChanged()
            }

            calculateTotal()
        }

        binding.btnCheckout.setOnClickListener {

            val selectedItems = cartList.filter { it.isSelected }

            if (selectedItems.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please select products to purchase!",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val itemsToCheckout = ArrayList(selectedItems)

            var total = 0.0
            itemsToCheckout.forEach {
                total += (it.price * it.quantity)
            }

            val intent = Intent(this, CheckoutActivity::class.java)

            intent.putExtra(
                "SELECTED_ITEMS",
                itemsToCheckout
            )

            intent.putExtra(
                "TOTAL_AMOUNT",
                total
            )

            startActivity(intent)
        }

        loadCartData()
    }

    private fun loadCartData() {
        lifecycleScope.launch {
            try {

                val response = RetrofitClient
                    .getInstance(this@CartActivity)
                    .getMyCart()

                if (response.isSuccessful && response.body() != null) {

                    cartList.clear()
                    cartList.addAll(response.body()!!)

                    cartAdapter = CartAdapter(
                        cartList,

                        onTotalChanged = {
                            calculateTotal()
                            checkIfAllSelected()
                        },

                        onDeleteClick = { itemToDelete, position ->
                            deleteCartItem(itemToDelete, position)
                        },

                        onQuantityChanged = { updatedItem ->
                            updateCartQuantityAPI(
                                updatedItem.cartId,
                                updatedItem.quantity
                            )
                        }
                    )

                    binding.rvCart.adapter = cartAdapter

                    calculateTotal()
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@CartActivity,
                    "Failed to load cart!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun updateCartQuantityAPI(
        cartId: Int,
        newQty: Int
    ) {

        lifecycleScope.launch {

            try {

                val response = RetrofitClient
                    .getInstance(this@CartActivity)
                    .updateCartQuantity(cartId, newQty)

                if (!response.isSuccessful) {

                    Toast.makeText(
                        this@CartActivity,
                        "Failed to sync quantity with server",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@CartActivity,
                    "Network error while updating quantity",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun deleteCartItem(
        item: CartItemDTO,
        position: Int
    ) {

        androidx.appcompat.app.AlertDialog.Builder(this)

            .setTitle("Confirmation")

            .setMessage(
                "Do you want to remove this product?"
            )

            .setPositiveButton("Remove") { _, _ ->

                lifecycleScope.launch {

                    try {

                        val response = RetrofitClient
                            .getInstance(this@CartActivity)
                            .removeCartItem(item.cartId)

                        if (response.isSuccessful) {

                            cartList.removeAt(position)

                            cartAdapter.notifyItemRemoved(position)

                            cartAdapter.notifyItemRangeChanged(
                                position,
                                cartList.size
                            )

                            calculateTotal()

                            checkIfAllSelected()

                            Toast.makeText(
                                this@CartActivity,
                                "Product removed",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                    } catch (e: Exception) {

                        Toast.makeText(
                            this@CartActivity,
                            "Network error!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    private fun calculateTotal() {

        var totalAmount = 0.0
        var totalItems = 0

        for (item in cartList) {

            if (item.isSelected) {

                totalAmount += (
                        item.price * item.quantity
                        )

                totalItems++
            }
        }

        binding.tvCartTotal.text =
            "${String.format("%,.0f", totalAmount)}đ"

        binding.btnCheckout.text =
            "Checkout ($totalItems)"
    }

    private fun checkIfAllSelected() {

        binding.cbSelectAll.setOnCheckedChangeListener(null)

        binding.cbSelectAll.isChecked =
            cartList.isNotEmpty() &&
                    cartList.all { it.isSelected }

        binding.cbSelectAll.setOnCheckedChangeListener { _, isChecked ->

            cartList.forEach {
                it.isSelected = isChecked
            }

            cartAdapter.notifyDataSetChanged()

            calculateTotal()
        }
    }
}