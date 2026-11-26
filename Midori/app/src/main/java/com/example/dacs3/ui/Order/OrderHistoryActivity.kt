package com.example.dacs3.ui.order

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.dacs3.adapter.OrderPagerAdapter
import com.example.dacs3.databinding.ActivityOrderHistoryBinding
import com.example.dacs3.ui.home.HomeActivity
import com.google.android.material.tabs.TabLayoutMediator

class OrderHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderHistoryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup Back button
        setSupportActionBar(binding.toolbarOrderHistory)
        binding.toolbarOrderHistory.setNavigationOnClickListener {

            // Go directly to HomeActivity
            val intent = Intent(this, HomeActivity::class.java)

            // Open Profile tab
            intent.putExtra("OPEN_FRAGMENT", "PROFILE")

            // Clear previous screens (Checkout, Cart...)
            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()
        }

        val targetTab = intent.getIntExtra("TARGET_TAB", 0)

        val pagerAdapter = OrderPagerAdapter(this)
        binding.viewPagerOrders.adapter = pagerAdapter

        TabLayoutMediator(
            binding.tabLayoutOrders,
            binding.viewPagerOrders
        ) { tab, position ->

            tab.text = when (position) {
                0 -> "Pending"
                1 -> "Shipping"
                2 -> "Completed"
                else -> ""
            }

        }.attach()

        binding.viewPagerOrders.setCurrentItem(targetTab, false)
    }
}