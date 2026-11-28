package com.fooddelivery.driver.models;

import com.google.gson.annotations.SerializedName;

public class ChatMessage {
    private int id;
    @SerializedName("session_id")
    private String sessionId;
    private String role;
    private String content;
    @SerializedName("created_at")
    private String createdAt;

    public ChatMessage() {}

    public ChatMessage(String role, String content, String createdAt) {
        this.role = role;
        this.content = content;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public String getSessionId() { return sessionId; }
    public String getRole() { return role; }
    public String getContent() { return content != null ? content : ""; }
    public String getCreatedAt() { return createdAt; }
    public boolean isUser() { return "user".equals(role); }
}
