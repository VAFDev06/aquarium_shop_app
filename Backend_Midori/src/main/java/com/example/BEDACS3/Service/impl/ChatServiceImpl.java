package com.example.BEDACS3.Service.impl;

import com.example.BEDACS3.Repository.ConversationRepository;
import com.example.BEDACS3.Repository.MessageRepository;
import com.example.BEDACS3.Repository.UserRepository;
import com.example.BEDACS3.Repository.entity.ConversationEntity;
import com.example.BEDACS3.Repository.entity.MessageEntity;
import com.example.BEDACS3.Repository.entity.UserEntity;
import com.example.BEDACS3.Service.ChatService;
import com.example.BEDACS3.Service.model.chat.ChatDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ChatServiceImpl implements ChatService {

    @Autowired
    private ConversationRepository conversationRepository;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private UserRepository userRepository;

    @Override
    public void processAndSaveMessage(int userId, int adminId, int senderId, String message, String messageType) {
        ConversationEntity conv = conversationRepository.findByUserId(userId);
        int convId;
        if (conv == null) {
            convId = conversationRepository.createConversation(userId, adminId);
        } else {
            convId = conv.getId();
            conversationRepository.updateTimestamp(convId);
        }

        messageRepository.saveMessage(convId, senderId, message, messageType);
    }

    @Override
    public List<ChatDTO> getChatHistory(int userId, int adminId) {
        ConversationEntity conv = conversationRepository.findByUserId(userId);
        List<ChatDTO> dtos = new ArrayList<>();

        if (conv != null) {
            List<MessageEntity> entities = messageRepository.getMessagesByConversationId(conv.getId());

            for (MessageEntity entity : entities) {
                ChatDTO dto = new ChatDTO();
                dto.setId(entity.getId());
                dto.setConversationId(entity.getConversationId());
                dto.setSenderId(entity.getSenderId());
                dto.setMessage(entity.getMessage());
                dto.setMessageType(entity.getMessageType());
                dto.setRead(entity.isRead());

                if (entity.getCreatedAt() != null) {
                    dto.setCreatedAt(entity.getCreatedAt().toString());
                }

                UserEntity user = userRepository.findById(entity.getSenderId());
                if (user != null) {
                    dto.setSenderName(user.getName());
                    dto.setSenderAvatar(user.getAvatar());
                    dto.setSenderRole(user.getRoleid());
                }

                dtos.add(dto);
            }
        }
        return dtos;
    }

    @Override
    public int getUnreadMessageCount(int userId) {
        return messageRepository.countUnreadMessages(userId);
    }

    @Override
    public void markChatAsRead(int userId, int adminId) {
        ConversationEntity conv = conversationRepository.findByUserId(userId);
        if (conv != null) {
            // Customer is reading: mark messages not sent by customer as read
            messageRepository.markMessagesAsRead(conv.getId(), userId);
        }
    }

    @Override
    public void markAdminChatAsRead(int userId, int adminId) {
        ConversationEntity conv = conversationRepository.findByUserId(userId);
        if (conv != null) {
            // Admin/Staff is reading: mark messages not sent by adminId as read
            messageRepository.markMessagesAsRead(conv.getId(), adminId);
        }
    }

    @Override
    public List<com.example.BEDACS3.Service.model.chat.ConversationDTO> getAdminConversations(int adminId) {
        return conversationRepository.getAdminConversations(adminId);
    }

    @Override
    public int getDefaultAdminId() {
        String sql = "SELECT id FROM users WHERE roleid = 1 LIMIT 1";
        try (java.sql.Connection conn = com.example.BEDACS3.Database.DatabaseDA.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 1;
    }
}

