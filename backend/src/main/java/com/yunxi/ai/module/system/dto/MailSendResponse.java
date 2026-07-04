package com.yunxi.ai.module.system.dto;

public class MailSendResponse {

    private Integer total;
    private Integer success;
    private Integer failed;

    public MailSendResponse() {
    }

    public MailSendResponse(Integer total, Integer success, Integer failed) {
        this.total = total;
        this.success = success;
        this.failed = failed;
    }

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }

    public Integer getSuccess() {
        return success;
    }

    public void setSuccess(Integer success) {
        this.success = success;
    }

    public Integer getFailed() {
        return failed;
    }

    public void setFailed(Integer failed) {
        this.failed = failed;
    }
}
