package com.yunxi.ai.module.admin.dto;

import javax.validation.constraints.NotEmpty;
import java.util.List;

public class BatchIdsRequest {

    @NotEmpty(message = "请选择要删除的数据")
    private List<Long> ids;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }
}
