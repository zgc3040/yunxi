package com.yunxi.ai.module.admin.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

public class AdminToolCategorySaveRequest {

    @NotBlank(message = "模块编码不能为空")
    private String code;

    @NotBlank(message = "模块名称不能为空")
    private String name;

    private String description;
    private Integer sortOrder = 0;

    @NotNull(message = "状态不能为空")
    private Integer enabled = 1;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }
}
