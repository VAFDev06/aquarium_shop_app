package com.example.dacs3.ui.admin

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.adapter.AdminConversationAdapter
import com.example.dacs3.databinding.ActivityAdminConversationListBinding
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.repository.ChatRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.util.UiState
import com.example.dacs3.viewmodel.AdminConversationViewModel
import com.example.dacs3.viewmodel.AdminConversationViewModelFactory

class AdminConversationListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminConversationListBinding
    private lateinit var viewModel: AdminConversationViewModel
    private lateinit var adapter: AdminConversationAdapter

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminConversationListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val tokenManager = TokenManager(this)
        val apiService = RetrofitClient.getInstance(this)
        val repository = ChatRepository(apiService, tokenManager)
        val factory = AdminConversationViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[AdminConversationViewModel::class.java]

        setupToolbar()
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadConversations()
    }

    private fun setupToolbar() {
        binding.toolbarAdminConversations.setNavigationOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        adapter = AdminConversationAdapter(emptyList()) { conversation ->
            val intent = Intent(this, AdminChatActivity::class.java).apply {
                putExtra("USER_ID", conversation.userId)
                putExtra("USER_NAME", conversation.userName)
                putExtra("USER_AVATAR", conversation.userAvatar)
            }
            startActivity(intent)
        }
        binding.rvAdminConversations.layoutManager = LinearLayoutManager(this)
        binding.rvAdminConversations.adapter = adapter
    }

    private fun setupListeners() {
        binding.swipeRefreshAdminConversations.setOnRefreshListener {
            viewModel.loadConversations()
        }
    }

    private fun observeViewModel() {
        viewModel.conversationsState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    if (!binding.swipeRefreshAdminConversations.isRefreshing) {
                        binding.pbAdminConversations.visibility = View.VISIBLE
                    }
                    binding.tvEmptyAdminConversations.visibility = View.GONE
                }
                is UiState.Success -> {
                    binding.pbAdminConversations.visibility = View.GONE
                    binding.swipeRefreshAdminConversations.isRefreshing = false
                    val list = state.data
                    adapter.updateList(list)
                    if (list.isEmpty()) {
                        binding.tvEmptyAdminConversations.visibility = View.VISIBLE
                    } else {
                        binding.tvEmptyAdminConversations.visibility = View.GONE
                    }
                }
                is UiState.Error -> {
                    binding.pbAdminConversations.visibility = View.GONE
                    binding.swipeRefreshAdminConversations.isRefreshing = false
                    Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
                }
                UiState.Idle -> {}
            }
        }

        viewModel.conversationUpdate.observe(this) {
            viewModel.loadConversations()
        }
    }
}
