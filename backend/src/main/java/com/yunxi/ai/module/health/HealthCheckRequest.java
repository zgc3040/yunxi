package com.yunxi.ai.module.health;

import javax.validation.constraints.NotBlank;

public class HealthCheckRequest {

    @NotBlank(message = "name 不能为空")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
