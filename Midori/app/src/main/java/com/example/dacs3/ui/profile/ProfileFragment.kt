package com.example.dacs3.ui.profile

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.dacs3.BuildConfig
import com.example.dacs3.R
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.databinding.FragmentProfileBinding
import com.example.dacs3.model.UserProfileDTO
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.network.SocketManager
import com.example.dacs3.ui.auth.LoginActivity
import com.example.dacs3.ui.order.OrderHistoryActivity
import com.example.dacs3.ui.staff.StaffOrderListActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var tokenManager: TokenManager
    private var currentUser: UserProfileDTO? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tokenManager = TokenManager(requireContext())
        setupListeners()
        loadUserProfile()
    }

    override fun onResume() {
        super.onResume()
        loadUserProfile()
    }

    private fun setupListeners() {
        binding.btnLogout.setOnClickListener {
            SocketManager.disconnect()
            tokenManager.clearTokens()
            val intent = Intent(requireActivity(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        binding.btnEditProfile.setOnClickListener {
            val intent = Intent(requireContext(), EditProfileActivity::class.java)
            intent.putExtra("EXTRA_NAME", currentUser?.name ?: "")
            intent.putExtra("EXTRA_EMAIL", currentUser?.email ?: "")
            intent.putExtra("EXTRA_PHONE", currentUser?.numberPhone ?: "")
            intent.putExtra("EXTRA_AVATAR", currentUser?.avatar ?: "")
            startActivity(intent)
        }

        binding.btnCart.setOnClickListener {
            startActivity(Intent(requireContext(), com.example.dacs3.ui.cart.CartActivity::class.java))
        }

        binding.btnPending.setOnClickListener {
            val intent = Intent(requireContext(), OrderHistoryActivity::class.java)
            intent.putExtra("TARGET_TAB", 0)
            startActivity(intent)
        }

        binding.btnShipping.setOnClickListener {
            val intent = Intent(requireContext(), OrderHistoryActivity::class.java)
            intent.putExtra("TARGET_TAB", 1)
            startActivity(intent)
        }

        binding.btnCompleted.setOnClickListener {
            val intent = Intent(requireContext(), OrderHistoryActivity::class.java)
            intent.putExtra("TARGET_TAB", 2)
            startActivity(intent)
        }

        binding.btnOrderHistory.setOnClickListener {
            val intent = Intent(requireContext(), OrderHistoryActivity::class.java)
            intent.putExtra("TARGET_TAB", 0)
            startActivity(intent)
        }

        binding.btnProfileInfo.setOnClickListener {
            val intent = Intent(requireContext(), EditProfileActivity::class.java)
            intent.putExtra("EXTRA_NAME", currentUser?.name ?: "")
            intent.putExtra("EXTRA_EMAIL", currentUser?.email ?: "")
            intent.putExtra("EXTRA_PHONE", currentUser?.numberPhone ?: "")
            intent.putExtra("EXTRA_AVATAR", currentUser?.avatar ?: "")
            startActivity(intent)
        }

        binding.btnChangePassword.setOnClickListener {
            startActivity(Intent(requireContext(), ChangePasswordActivity::class.java))
        }

        binding.btnMessages.setOnClickListener {
            findNavController().navigate(R.id.action_nav_profile_to_chatFragment)
        }

        // Staff / Admin Dashboard Button
        try {
            binding.btnStaffOrders.setOnClickListener {
                val role = tokenManager.getUserRole()?.lowercase() ?: ""
                if (role == "admin" || role == "role_admin") {
                    startActivity(Intent(requireContext(), com.example.dacs3.ui.admin.AdminDashboardActivity::class.java))
                } else if (role == "staff" || role == "role_staff") {
                    startActivity(Intent(requireContext(), com.example.dacs3.ui.staff.StaffDashboardActivity::class.java))
                } else {
                    startActivity(Intent(requireContext(), com.example.dacs3.ui.order.OrderHistoryActivity::class.java))
                }
            }
        } catch (e: Exception) {
            Log.d("Profile", "btnStaffOrders not in layout yet")
        }
    }

    private fun loadUserProfile() {
        binding.tvUserName.text = "Loading..."
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.getInstance(requireContext()).getUserProfile()
                if (_binding == null || !isAdded) return@launch
                if (response.isSuccessful && response.body() != null) {
                    val userProfile = response.body()!!
                    currentUser = userProfile
                    binding.tvUserName.text = userProfile.name ?: "Name not updated"

                    if (!userProfile.avatar.isNullOrEmpty()) {
                        val imageUrl = if (userProfile.avatar.startsWith("http")) userProfile.avatar else "${BuildConfig.UPLOAD_BASE_URL}${userProfile.avatar}"
                        Glide.with(requireContext()).load(imageUrl).circleCrop()
                            .placeholder(R.drawable.logomidori).error(R.drawable.logomidori)
                            .into(binding.imgAvatar)
                    } else {
                        Glide.with(requireContext()).load(R.drawable.logomidori).circleCrop().into(binding.imgAvatar)
                    }

                    val pending = userProfile.pendingCount ?: 0
                    binding.tvPendingCount.text = pending.toString()
                    binding.tvPendingCount.visibility = if (pending > 0) View.VISIBLE else View.GONE

                    val shipping = userProfile.shippingCount ?: 0
                    binding.tvShippingCount.text = shipping.toString()
                    binding.tvShippingCount.visibility = if (shipping > 0) View.VISIBLE else View.GONE

                    val completed = userProfile.completedCount ?: 0
                    binding.tvCompletedCount.text = completed.toString()
                    binding.tvCompletedCount.visibility = if (completed > 0) View.VISIBLE else View.GONE

                    // Show Staff Orders / Admin button if user is STAFF or ADMIN
                    val role = tokenManager.getUserRole()?.lowercase() ?: ""
                    try {
                        binding.btnStaffOrders.visibility = if (role.contains("staff") || role.contains("admin")) View.VISIBLE else View.GONE
                    } catch (e: Exception) {}

                } else {
                    Log.e("Profile", "API Error: ${response.code()}")
                    if (response.code() == 403) {
                        Toast.makeText(requireContext(), "Your session has expired. Please log in again!", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Profile", "Network error: ${e.message}")
                _binding?.tvUserName?.text = "Connection error"
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}