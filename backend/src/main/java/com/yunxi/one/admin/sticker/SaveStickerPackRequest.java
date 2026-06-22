package com.yunxi.one.admin.sticker;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SaveStickerPackRequest {

    @NotBlank(message = "集合名称不能为空")
    @Size(max = 100, message = "集合名称不能超过100个字符")
    private String name;

    @Size(max = 500, message = "描述不能超过500个字符")
    private String description;

    private Integer sortOrder = 0;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
