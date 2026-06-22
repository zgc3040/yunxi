package com.yunxi.one.model;

public enum ModelRole {
    SYSTEM("system"),
    USER("user"),
    ASSISTANT("assistant");

    private final String value;

    ModelRole(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
