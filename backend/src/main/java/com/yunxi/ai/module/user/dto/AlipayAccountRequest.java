package com.yunxi.ai.module.user.dto;

import javax.validation.constraints.NotBlank;

public class AlipayAccountRequest {

    @NotBlank(message = "收款姓名不能为空")
    private String realName;

    @NotBlank(message = "支付宝账号不能为空")
    private String account;

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }
}
