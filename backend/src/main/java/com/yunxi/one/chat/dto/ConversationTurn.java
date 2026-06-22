package com.yunxi.one.chat.dto;

public class ConversationTurn {

    private String user;
    private String assistant;

    public ConversationTurn() {
    }

    public ConversationTurn(String user, String assistant) {
        this.user = user;
        this.assistant = assistant;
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
}
