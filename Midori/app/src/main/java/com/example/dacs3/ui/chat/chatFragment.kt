package com.example.dacs3.ui.chat

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.adapter.ChatAdapter
import com.example.dacs3.databinding.FragmentChatBinding
import com.example.dacs3.network.RetrofitClient
import com.example.dacs3.network.SocketState
import com.example.dacs3.repository.ChatRepository
import com.example.dacs3.viewmodel.ChatViewModel
import com.example.dacs3.viewmodel.ChatViewModelFactory
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

class chatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: ChatViewModel
    private lateinit var chatAdapter: ChatAdapter

    private var targetAdminId: Int = 1
    private var myUserId = -1
    private val messageList = mutableListOf<com.example.dacs3.model.ChatDTO>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tokenManager = TokenManager(requireContext())
        myUserId = tokenManager.getUserId()

        setupViewModel()
        setupRecyclerView()
        setupActions()
        observeViewModel()

        viewModel.initDefaultAdmin()
    }

    private fun setupViewModel() {
        val tokenManager = TokenManager(requireContext())
        val apiService = RetrofitClient.getInstance(requireContext())
        val repository = ChatRepository(apiService, tokenManager)
        viewModel = ViewModelProvider(this, ChatViewModelFactory(repository))[ChatViewModel::class.java]
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(currentUserId = myUserId, isShopSide = false, targetUserId = targetAdminId)
        binding.rvChatMessages.apply {
            adapter = chatAdapter
            layoutManager = LinearLayoutManager(requireContext()).apply {
                stackFromEnd = true
            }
        }
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        binding.btnSend.setOnClickListener {
            val msg = binding.etMessageInput.text.toString().trim()
            if (msg.isNotEmpty()) {
                viewModel.sendTextMessage(targetAdminId, msg)
                binding.etMessageInput.text.clear()
            }
        }

        binding.btnAddMedia.setOnClickListener {
            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    private fun observeViewModel() {
        viewModel.defaultAdmin.observe(viewLifecycleOwner) { (adminId, _) ->
            targetAdminId = adminId
            binding.tvShopName.text = "Midori Shop"
            viewModel.loadHistory(targetAdminId)
            viewModel.startRealtimeChat(myUserId, targetAdminId)
            viewModel.markMessagesAsRead(targetAdminId)
        }

        viewModel.connectionState.observe(viewLifecycleOwner) { state ->
            when (state) {
                SocketState.CONNECTED -> {
                    binding.tvOnlineStatus.text = "Online"
                    binding.tvOnlineStatus.setTextColor(android.graphics.Color.parseColor("#16A34A"))
                }
                SocketState.CONNECTING -> {
                    binding.tvOnlineStatus.text = "Connecting..."
                    binding.tvOnlineStatus.setTextColor(android.graphics.Color.parseColor("#EAB308"))
                }
                SocketState.DISCONNECTED -> {
                    binding.tvOnlineStatus.text = "Offline"
                    binding.tvOnlineStatus.setTextColor(android.graphics.Color.parseColor("#94A3B8"))
                }
                null -> {}
            }
        }

        viewModel.chatHistory.observe(viewLifecycleOwner) { history ->
            messageList.clear()
            messageList.addAll(history)
            chatAdapter.submitList(messageList.toList())
            if (messageList.isNotEmpty()) {
                binding.rvChatMessages.scrollToPosition(messageList.size - 1)
            }
        }

        viewModel.sentMessageResult.observe(viewLifecycleOwner) { newlySentMsg ->
            if (!messageList.any { it.id == newlySentMsg.id }) {
                messageList.add(newlySentMsg)
                chatAdapter.submitList(messageList.toList()) {
                    binding.rvChatMessages.scrollToPosition(messageList.size - 1)
                }
            }
        }

        viewModel.newMessage.observe(viewLifecycleOwner) { newMsg ->
            if (!messageList.any { it.id == newMsg.id }) {
                messageList.add(newMsg)
                chatAdapter.submitList(messageList.toList()) {
                    binding.rvChatMessages.scrollToPosition(messageList.size - 1)
                }
            }
        }
    }

    private val pickMedia = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val contentResolver = requireContext().contentResolver
            val inputStream = contentResolver.openInputStream(uri)

            val tempFile = File(requireContext().cacheDir, "temp_chat_image.jpg")
            val outputStream = FileOutputStream(tempFile)
            inputStream?.copyTo(outputStream)

            val requestFile = tempFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("image", tempFile.name, requestFile)

            viewModel.uploadAndSendImage(targetAdminId, body)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}