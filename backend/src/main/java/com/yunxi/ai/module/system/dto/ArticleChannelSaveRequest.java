package com.yunxi.ai.module.system.dto;

public class ArticleChannelSaveRequest {
    private String name;
    private Integer hot;
    private Integer sortOrder;
    private Integer enabled;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getHot() { return hot; }
    public void setHot(Integer hot) { this.hot = hot; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
}
