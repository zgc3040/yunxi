package com.yunxi.ai.module.system.dto;

import java.util.Date;

public class ArticleChannelResponse {
    private Long id;
    private String name;
    private Integer hot;
    private Integer sortOrder;
    private Integer enabled;
    private Date createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getHot() { return hot; }
    public void setHot(Integer hot) { this.hot = hot; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}
