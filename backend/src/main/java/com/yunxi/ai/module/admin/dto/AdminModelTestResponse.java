package com.yunxi.ai.module.admin.dto;

public class AdminModelTestResponse {

    private boolean available;
    private String message;
    private String modelName;

    public AdminModelTestResponse(boolean available, String message, String modelName) {
        this.available = available;
        this.message = message;
        this.modelName = modelName;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }
}
