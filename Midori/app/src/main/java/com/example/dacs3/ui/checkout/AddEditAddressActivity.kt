package com.example.dacs3.ui.checkout

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.dacs3.api.ApiService
import com.example.dacs3.databinding.ActivityAddEditAddressBinding
import com.example.dacs3.model.AddressDTO
import com.example.dacs3.network.RetrofitClient
import kotlinx.coroutines.launch

class AddEditAddressActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditAddressBinding
    private var addressId: Int = -1
    private var hotelList: List<ApiService.HotelDTO> = emptyList()
    private var selectedHotelId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditAddressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarAddEdit)
        binding.toolbarAddEdit.setNavigationOnClickListener { finish() }

        val addressData = intent.getSerializableExtra("EXTRA_ADDRESS") as? AddressDTO
        if (addressData != null) {
            addressId = addressData.id
            binding.toolbarAddEdit.title = "Edit delivery information"
            binding.edtFullName.setText(addressData.guestName)
            binding.edtRoomNumber.setText(addressData.roomNumber)
            selectedHotelId = addressData.hotelId
        } else {
            binding.toolbarAddEdit.title = "Add new delivery address"
        }

        loadHotelsFromApi(addressData)

        binding.btnSaveAddress.setOnClickListener {
            performSave()
        }
    }

    private fun loadHotelsFromApi(addressData: AddressDTO?) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.getInstance(this@AddEditAddressActivity).getHotels()
                if (response.isSuccessful && response.body() != null) {
                    hotelList = response.body()!!
                    setupHotelDropdown()
                    // If editing, pre-select existing hotel
                    if (addressData != null) {
                        val oldHotel = hotelList.find { it.id == selectedHotelId }
                        if (oldHotel != null) {
                            binding.actHotel.setText(oldHotel.name, false)
                        }
                    }
                } else {
                    Toast.makeText(this@AddEditAddressActivity, "Cannot load hotel list", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@AddEditAddressActivity, "Network error loading hotels", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupHotelDropdown() {
        val hotelNames = hotelList.map { it.name }
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            hotelNames
        )
        binding.actHotel.setAdapter(adapter)
        binding.actHotel.setOnItemClickListener { _, _, position, _ ->
            selectedHotelId = hotelList[position].id
        }
    }

    private fun performSave() {
        val guestName = binding.edtFullName.text.toString().trim()
        val roomNumber = binding.edtRoomNumber.text.toString().trim()

        if (guestName.isEmpty() || roomNumber.isEmpty() || selectedHotelId == -1) {
            Toast.makeText(this, "Please enter and select all required information", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSaveAddress.isEnabled = false

        lifecycleScope.launch {
            try {
                val api = RetrofitClient.getInstance(this@AddEditAddressActivity)
                val body = HashMap<String, Any>()
                body["guestName"] = guestName
                body["roomNumber"] = roomNumber
                body["hotelId"] = selectedHotelId
                if (addressId != -1) body["id"] = addressId

                val response = if (addressId == -1) api.addAddress(body) else api.updateAddress(body)

                if (response.isSuccessful) {
                    Toast.makeText(this@AddEditAddressActivity, "Information saved successfully!", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@AddEditAddressActivity, "Failed to save", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@AddEditAddressActivity, "Network error", Toast.LENGTH_SHORT).show()
            } finally {
                binding.btnSaveAddress.isEnabled = true
            }
        }
    }
}