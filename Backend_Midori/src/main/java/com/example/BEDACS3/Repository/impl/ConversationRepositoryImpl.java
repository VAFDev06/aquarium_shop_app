package com.example.BEDACS3.Repository.impl;

import com.example.BEDACS3.Database.DatabaseDA;
import com.example.BEDACS3.Repository.ConversationRepository;
import com.example.BEDACS3.Repository.entity.ConversationEntity;
import org.springframework.stereotype.Repository;

import java.sql.*;

@Repository
public class ConversationRepositoryImpl implements ConversationRepository {

    @Override
    public int createConversation(int userId, int adminId) {
        String sql = "INSERT INTO conversations (user_id, admin_id, created_at, updated_at) VALUES (?, ?, NOW(), NOW())";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, userId);
            ps.setInt(2, adminId);
            ps.executeUpdate();

            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    @Override
    public ConversationEntity findByUserId(int userId) {
        String sql = "SELECT * FROM conversations WHERE user_id = ? ORDER BY id DESC LIMIT 1";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new ConversationEntity(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getInt("admin_id"),
                        rs.getTimestamp("created_at"),
                        rs.getTimestamp("updated_at")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public ConversationEntity findByUserIdAndAdminId(int userId, int adminId) {
        String sql = "SELECT * FROM conversations WHERE user_id = ? AND admin_id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, adminId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new ConversationEntity(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getInt("admin_id"),
                        rs.getTimestamp("created_at"),
                        rs.getTimestamp("updated_at")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public ConversationEntity findById(int id) {
        String sql = "SELECT * FROM conversations WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new ConversationEntity(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getInt("admin_id"),
                        rs.getTimestamp("created_at"),
                        rs.getTimestamp("updated_at")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public void updateTimestamp(int conversationId) {
        String sql = "UPDATE conversations SET updated_at = NOW() WHERE id = ?";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public java.util.List<com.example.BEDACS3.Service.model.chat.ConversationDTO> getAdminConversations(int adminId) {
        java.util.List<com.example.BEDACS3.Service.model.chat.ConversationDTO> list = new java.util.ArrayList<>();
        String sql = "SELECT c.id, c.user_id, c.admin_id, u.name as userName, u.avatar as userAvatar, " +
                "  (SELECT message FROM messages WHERE conversation_id = c.id ORDER BY created_at DESC, id DESC LIMIT 1) as lastMessage, " +
                "  (SELECT created_at FROM messages WHERE conversation_id = c.id ORDER BY created_at DESC, id DESC LIMIT 1) as lastMessageTime, " +
                "  (SELECT COUNT(*) FROM messages WHERE conversation_id = c.id AND sender_id = c.user_id AND is_read = false) as unreadCount " +
                "FROM conversations c " +
                "JOIN users u ON c.user_id = u.id " +
                "WHERE c.id IN (SELECT MAX(id) FROM conversations GROUP BY user_id) " +
                "ORDER BY c.updated_at DESC";
        try (Connection conn = DatabaseDA.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                com.example.BEDACS3.Service.model.chat.ConversationDTO dto = new com.example.BEDACS3.Service.model.chat.ConversationDTO();
                dto.setId(rs.getInt("id"));
                dto.setUserId(rs.getInt("user_id"));
                dto.setAdminId(rs.getInt("admin_id"));
                dto.setUserName(rs.getString("userName"));
                dto.setUserAvatar(rs.getString("userAvatar"));
                dto.setLastMessage(rs.getString("lastMessage"));
                Timestamp ts = rs.getTimestamp("lastMessageTime");
                if (ts != null) {
                    dto.setLastMessageTime(ts.toString());
                }
                dto.setUnreadCount(rs.getInt("unreadCount"));
                list.add(dto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}