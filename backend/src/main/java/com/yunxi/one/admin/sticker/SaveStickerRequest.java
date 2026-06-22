package com.yunxi.one.admin.sticker;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SaveStickerRequest {

    @NotBlank(message = "名称标识不能为空")
    @Size(max = 50, message = "名称标识不能超过50个字符")
    private String name;

    @NotBlank(message = "显示名称不能为空")
    @Size(max = 100, message = "显示名称不能超过100个字符")
    private String displayName;

    private Long packId;

    private Integer sortOrder = 0;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public Long getPackId() { return packId; }
    public void setPackId(Long packId) { this.packId = packId; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
