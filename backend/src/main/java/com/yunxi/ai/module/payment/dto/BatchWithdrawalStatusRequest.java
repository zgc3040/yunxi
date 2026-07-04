package com.yunxi.ai.module.payment.dto;

import javax.validation.constraints.NotEmpty;
import java.util.List;

public class BatchWithdrawalStatusRequest {

    @NotEmpty(message = "请选择要操作的提现订单")
    private List<Long> ids;

    private String status;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
