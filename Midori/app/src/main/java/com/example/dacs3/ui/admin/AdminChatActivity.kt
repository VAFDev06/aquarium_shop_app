package com.example.dacs3.ui.admin

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.dacs3.R
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.adapter.ChatAdapter
import com.example.dacs3.databinding.ActivityAdminChatBinding
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.network.SocketState
import com.example.dacs3.repository.ChatRepository
import com.example.dacs3.util.LocaleHelper
import com.example.dacs3.viewmodel.AdminChatViewModel
import com.example.dacs3.viewmodel.AdminChatViewModelFactory

class AdminChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminChatBinding
    private lateinit var viewModel: AdminChatViewModel
    private lateinit var chatAdapter: ChatAdapter

    private var targetUserId: Int = -1
    private var targetUserName: String? = null
    private var targetUserAvatar: String? = null
    private val messageList = mutableListOf<com.example.dacs3.model.ChatDTO>()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        targetUserId = intent.getIntExtra("USER_ID", -1)
        targetUserName = intent.getStringExtra("USER_NAME")
        targetUserAvatar = intent.getStringExtra("USER_AVATAR")

        val tokenManager = TokenManager(this)
        val apiService = RetrofitClient.getInstance(this)
        val repository = ChatRepository(apiService, tokenManager)
        val factory = AdminChatViewModelFactory(repository, tokenManager)
        viewModel = ViewModelProvider(this, factory)[AdminChatViewModel::class.java]

        setupUI()
        setupRecyclerView()
        setupListeners()
        observeViewModel()

        if (targetUserId != -1) {
            viewModel.startChat(targetUserId)
        }
    }

    private fun setupUI() {
        binding.tvUserName.text = targetUserName ?: "Guest #${targetUserId}"

        val avatarUrl = if (!targetUserAvatar.isNullOrEmpty()) {
            if (targetUserAvatar!!.startsWith("http")) targetUserAvatar else "${com.example.dacs3.BuildConfig.UPLOAD_BASE_URL}$targetUserAvatar"
        } else null

        Glide.with(this)
            .load(avatarUrl)
            .placeholder(R.drawable.logomidori)
            .error(R.drawable.logomidori)
            .into(binding.ivUserAvatar)
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(
            currentUserId = viewModel.currentAdminId,
            isShopSide = true,
            targetUserId = targetUserId
        )
        binding.rvAdminChatMessages.apply {
            adapter = chatAdapter
            layoutManager = LinearLayoutManager(this@AdminChatActivity).apply {
                stackFromEnd = true
            }
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnSend.setOnClickListener {
            val text = binding.etMessageInput.text.toString().trim()
            if (text.isNotEmpty() && targetUserId != -1) {
                viewModel.sendMessage(targetUserId, text)
                binding.etMessageInput.text.clear()
            }
        }
    }

    private fun observeViewModel() {
        viewModel.connectionState.observe(this) { state ->
            when (state) {
                SocketState.CONNECTED -> {
                    binding.tvOnlineStatus.text = "Connected • Live"
                    binding.tvOnlineStatus.setTextColor(android.graphics.Color.parseColor("#16A34A"))
                }
                SocketState.CONNECTING -> {
                    binding.tvOnlineStatus.text = "Connecting..."
                    binding.tvOnlineStatus.setTextColor(android.graphics.Color.parseColor("#EAB308"))
                }
                SocketState.DISCONNECTED -> {
                    binding.tvOnlineStatus.text = "Disconnected"
                    binding.tvOnlineStatus.setTextColor(android.graphics.Color.parseColor("#94A3B8"))
                }
                null -> {}
            }
        }

        viewModel.chatHistory.observe(this) { history ->
            messageList.clear()
            messageList.addAll(history)
            chatAdapter.submitList(messageList.toList())
            if (messageList.isNotEmpty()) {
                binding.rvAdminChatMessages.scrollToPosition(messageList.size - 1)
            }
        }

        viewModel.sentMessageResult.observe(this) { newlySentMsg ->
            if (!messageList.any { it.id == newlySentMsg.id }) {
                messageList.add(newlySentMsg)
                chatAdapter.submitList(messageList.toList()) {
                    binding.rvAdminChatMessages.scrollToPosition(messageList.size - 1)
                }
            }
        }

        viewModel.newMessage.observe(this) { newMsg ->
            val isSameConv = (messageList.isNotEmpty() && newMsg.conversationId == messageList[0].conversationId)
            val isRelevantSender = (newMsg.senderId == targetUserId || newMsg.senderRole == 1 || newMsg.senderRole == 2 || newMsg.senderId == viewModel.currentAdminId)
            if (isSameConv || isRelevantSender) {
                if (!messageList.any { it.id == newMsg.id }) {
                    messageList.add(newMsg)
                    chatAdapter.submitList(messageList.toList()) {
                        binding.rvAdminChatMessages.scrollToPosition(messageList.size - 1)
                    }
                    viewModel.markRead(targetUserId)
                }
            }
        }
    }
}
