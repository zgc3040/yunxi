package com.yunxi.ai.module.system.dto;

public class TutorialCategorySaveRequest {
    private String name;
    private Integer sortOrder;
    private Integer enabled;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
}
