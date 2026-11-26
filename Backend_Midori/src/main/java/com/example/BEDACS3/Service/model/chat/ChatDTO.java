package com.example.BEDACS3.Service.model.chat;

public class ChatDTO {
    private int id;
    private int conversationId;
    private int senderId;
    private int senderRole;
    private String senderName;
    private String senderAvatar;

    private String message;
    private String messageType;

    private boolean isRead;
    private String createdAt;

    public ChatDTO() {
    }

    public ChatDTO(int id, int conversationId, int senderId, int senderRole, String senderName, String senderAvatar, String message, String messageType, boolean isRead, String createdAt) {
        this.id = id;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.senderRole = senderRole;
        this.senderName = senderName;
        this.senderAvatar = senderAvatar;
        this.message = message;
        this.messageType = messageType;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }

    public ChatDTO(int id, int conversationId, int senderId, String senderName, String senderAvatar, String message, String messageType, boolean isRead, String createdAt) {
        this(id, conversationId, senderId, 0, senderName, senderAvatar, message, messageType, isRead, createdAt);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getConversationId() {
        return conversationId;
    }

    public void setConversationId(int conversationId) {
        this.conversationId = conversationId;
    }

    public int getSenderId() {
        return senderId;
    }

    public void setSenderId(int senderId) {
        this.senderId = senderId;
    }

    public int getSenderRole() {
        return senderRole;
    }

    public void setSenderRole(int senderRole) {
        this.senderRole = senderRole;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderAvatar() {
        return senderAvatar;
    }

    public void setSenderAvatar(String senderAvatar) {
        this.senderAvatar = senderAvatar;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getMessageType() {
        return messageType;
    }

    public void setMessageType(String messageType) {
        this.messageType = messageType;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
