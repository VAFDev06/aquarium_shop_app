package com.example.BEDACS3.Repository;

import com.example.BEDACS3.Repository.entity.ConversationEntity;
import com.example.BEDACS3.Service.model.chat.ConversationDTO;
import java.util.List;

public interface ConversationRepository {
    int createConversation(int userId, int adminId);
    ConversationEntity findByUserId(int userId);
    ConversationEntity findByUserIdAndAdminId(int userId, int adminId);
    ConversationEntity findById(int id);
    void updateTimestamp(int conversationId);
    List<ConversationDTO> getAdminConversations(int adminId);
}

