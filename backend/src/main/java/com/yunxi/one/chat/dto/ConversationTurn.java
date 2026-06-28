package com.yunxi.one.chat.dto;

import java.time.OffsetDateTime;

public class ConversationTurn {

    private String user;
    private String assistant;
    private OffsetDateTime timestamp;

    public ConversationTurn() {
    }

    public ConversationTurn(String user, String assistant) {
        this.user = user;
        this.assistant = assistant;
    }

    public ConversationTurn(String user, String assistant, OffsetDateTime timestamp) {
        this.user = user;
        this.assistant = assistant;
        this.timestamp = timestamp;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public String getAssistant() {
        return assistant;
    }

    public void setAssistant(String assistant) {
        this.assistant = assistant;
    }

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(OffsetDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
