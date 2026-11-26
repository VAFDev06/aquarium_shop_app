package com.example.dacs3.ui.checkout

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.databinding.ActivityCheckoutBinding
import com.example.dacs3.model.AddressDTO
import com.example.dacs3.model.CartItemDTO
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.ui.order.OrderHistoryActivity
import kotlinx.coroutines.launch
import org.json.JSONObject

class CheckoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutBinding
    private var selectedItems = ArrayList<CartItemDTO>()
    private var totalAmount = 0.0

    private val shippingFee = 30000.0

    private var currentAddressId: Int = -1

    private val addressSelectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->

        if (result.resultCode == Activity.RESULT_OK) {

            val data = result.data

            val selectedAddress =
                data?.getSerializableExtra("SELECTED_ADDRESS") as? AddressDTO

            selectedAddress?.let {

                currentAddressId = it.id

                binding.tvCheckoutNamePhone.text =
                    "${it.guestName} | Room: ${it.roomNumber}"

                binding.tvCheckoutAddress.text =
                    it.fullAddress
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarCheckout)

        binding.toolbarCheckout.setNavigationOnClickListener {
            finish()
        }

        selectedItems =
            intent.getSerializableExtra("SELECTED_ITEMS")
                    as? ArrayList<CartItemDTO>
                ?: arrayListOf()

        totalAmount =
            intent.getDoubleExtra("TOTAL_AMOUNT", 0.0)

        setupUI()
        setupRecyclerView()

        binding.cardAddressSection.setOnClickListener {

            val intent =
                Intent(
                    this,
                    AddressSelectionActivity::class.java
                )

            addressSelectionLauncher.launch(intent)
        }

        binding.btnPlaceOrder.setOnClickListener {
            performPlaceOrder()
        }
    }

    private fun setupUI() {

        binding.tvCheckoutNamePhone.text =
            "Please select a delivery location"

        binding.tvCheckoutAddress.text =
            "Tap here to select Hotel & Room"

        binding.tvSubTotal.text =
            "${String.format("%,.0f", totalAmount)}đ"

        val finalTotal =
            totalAmount + shippingFee

        binding.tvFinalTotalDetail.text =
            "${String.format("%,.0f", finalTotal)}đ"

        binding.tvFinalTotalBottom.text =
            "${String.format("%,.0f", finalTotal)}đ"
    }

    private fun setupRecyclerView() {

        binding.rvCheckoutItems.layoutManager =
            LinearLayoutManager(this)

        binding.rvCheckoutItems.adapter =
            CheckoutItemAdapter(selectedItems)
    }

    private fun performPlaceOrder() {

        if (currentAddressId == -1) {

            Toast.makeText(
                this,
                "Please select a hotel and room!",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val paymentMethod = when {
            binding.rbVisa.isChecked -> "VISA"
            binding.rbZaloPay.isChecked -> "ZaloPay"
            else -> "COD"
        }

        binding.btnPlaceOrder.isEnabled = false

        lifecycleScope.launch {
            try {
                val finalTotal = totalAmount + shippingFee
                val request = com.example.dacs3.model.OrderRequest(
                    addressId = currentAddressId,
                    totalAmount = finalTotal,
                    paymentMethod = paymentMethod,
                    items = selectedItems
                )

                if (paymentMethod == "ZaloPay") {
                    Toast.makeText(
                        this@CheckoutActivity,
                        "Creating ZaloPay order...",
                        Toast.LENGTH_SHORT
                    ).show()

                    val response = RetrofitClient
                        .getInstance(this@CheckoutActivity)
                        .createZaloPayOrder(request)

                    if (response.isSuccessful) {
                        val responseString = response.body()?.string() ?: ""
                        val jsonObject = JSONObject(responseString)

                        if (jsonObject.has("return_code") && jsonObject.getInt("return_code") == 1) {
                            val orderUrl = jsonObject.getString("order_url")
                            val appTransId = jsonObject.getString("app_trans_id")

                            val prefs = getSharedPreferences("ZaloPayPrefs", Context.MODE_PRIVATE)
                            prefs.edit()
                                .putString("pending_trans_id", appTransId)
                                .putInt("saved_address_id", currentAddressId)
                                .apply()

                            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(orderUrl))
                            startActivity(browserIntent)
                        } else {
                            val errorMsg = if (jsonObject.has("return_message")) {
                                jsonObject.getString("return_message")
                            } else {
                                "Unknown error"
                            }
                            Toast.makeText(
                                this@CheckoutActivity,
                                "ZaloPay error: $errorMsg",
                                Toast.LENGTH_LONG
                            ).show()
                            binding.btnPlaceOrder.isEnabled = true
                        }
                    } else {
                        val errorMsg = response.errorBody()?.string() ?: "ZaloPay server error"
                        Toast.makeText(this@CheckoutActivity, errorMsg, Toast.LENGTH_SHORT).show()
                        binding.btnPlaceOrder.isEnabled = true
                    }

                } else if (paymentMethod == "VISA") {
                    Toast.makeText(
                        this@CheckoutActivity,
                        "Processing Visa payment...",
                        Toast.LENGTH_SHORT
                    ).show()

                    val paymentPayload = mapOf<String, Any>(
                        "amount" to finalTotal,
                        "currency" to "VND"
                    )

                    val visaResponse = RetrofitClient
                        .getInstance(this@CheckoutActivity)
                        .processVisaPayment(paymentPayload)

                    if (visaResponse.isSuccessful && visaResponse.body()?.get("success") == true) {
                        // Visa authorized, place order
                        val orderResponse = RetrofitClient
                            .getInstance(this@CheckoutActivity)
                            .placeOrder(request)

                        if (orderResponse.isSuccessful) {
                            Toast.makeText(
                                this@CheckoutActivity,
                                "Visa payment & order placed successfully!",
                                Toast.LENGTH_LONG
                            ).show()

                            val intent = Intent(this@CheckoutActivity, OrderHistoryActivity::class.java).apply {
                                putExtra("TARGET_TAB", 0)
                            }
                            startActivity(intent)
                            finish()
                        } else {
                            val errorMsg = orderResponse.errorBody()?.string() ?: "Failed to place order after payment"
                            Toast.makeText(this@CheckoutActivity, errorMsg, Toast.LENGTH_LONG).show()
                            binding.btnPlaceOrder.isEnabled = true
                        }
                    } else {
                        val errorMsg = visaResponse.body()?.get("message")?.toString() ?: "Payment failed. Please try again."
                        Toast.makeText(this@CheckoutActivity, errorMsg, Toast.LENGTH_LONG).show()
                        binding.btnPlaceOrder.isEnabled = true
                    }

                } else {
                    // COD
                    val response = RetrofitClient
                        .getInstance(this@CheckoutActivity)
                        .placeOrder(request)

                    if (response.isSuccessful) {
                        Toast.makeText(
                            this@CheckoutActivity,
                            "Order placed successfully!",
                            Toast.LENGTH_LONG
                        ).show()

                        val intent = Intent(this@CheckoutActivity, OrderHistoryActivity::class.java).apply {
                            putExtra("TARGET_TAB", 0)
                        }
                        startActivity(intent)
                        finish()
                    } else {
                        val errorMsg = response.errorBody()?.string() ?: "Server error while placing order!"
                        Toast.makeText(this@CheckoutActivity, errorMsg, Toast.LENGTH_LONG).show()
                        binding.btnPlaceOrder.isEnabled = true
                    }
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@CheckoutActivity,
                    "ERROR: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

                binding.btnPlaceOrder.isEnabled = true
            }
        }
    }

    override fun onResume() {

        super.onResume()

        val prefs =
            getSharedPreferences(
                "ZaloPayPrefs",
                Context.MODE_PRIVATE
            )

        val savedTransId =
            prefs.getString(
                "pending_trans_id",
                null
            )

        if (savedTransId != null) {

            val savedAddressId =
                prefs.getInt(
                    "saved_address_id",
                    -1
                )

            if (currentAddressId == -1) {
                currentAddressId = savedAddressId
            }

            prefs.edit().clear().apply()

            checkPaymentStatus(savedTransId)
        }
    }

    private fun checkPaymentStatus(
        appTransId: String
    ) {

        Toast.makeText(
            this,
            "Checking transaction...",
            Toast.LENGTH_SHORT
        ).show()

        binding.btnPlaceOrder.isEnabled = false

        lifecycleScope.launch {

            try {

                val finalTotal =
                    totalAmount + shippingFee

                val request =
                    com.example.dacs3.model.OrderRequest(
                        addressId = currentAddressId,
                        totalAmount = finalTotal,
                        paymentMethod = "ZaloPay",
                        items = selectedItems
                    )

                val response =
                    RetrofitClient
                        .getInstance(this@CheckoutActivity)
                        .checkZaloPayStatus(
                            appTransId,
                            request
                        )

                if (response.isSuccessful) {

                    Toast.makeText(
                        this@CheckoutActivity,
                        "ZaloPay payment successful!",
                        Toast.LENGTH_LONG
                    ).show()

                    val orderIntent =
                        Intent(
                            this@CheckoutActivity,
                            OrderHistoryActivity::class.java
                        )

                    orderIntent.putExtra(
                        "TARGET_TAB",
                        0
                    )

                    startActivity(orderIntent)
                    finish()

                } else {

                    val errorBody =
                        response.errorBody()?.string()
                            ?: "Transaction failed or was cancelled!"

                    Toast.makeText(
                        this@CheckoutActivity,
                        errorBody,
                        Toast.LENGTH_LONG
                    ).show()

                    binding.btnPlaceOrder.isEnabled = true
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@CheckoutActivity,
                    "ERROR: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

                binding.btnPlaceOrder.isEnabled = true
            }
        }
    }
}