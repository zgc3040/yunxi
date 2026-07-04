package com.yunxi.ai.module.admin.dto;

public class AdminAgentUpdateRequest {
    private Integer isAgent;
    private Long agentPackageId;

    public Integer getIsAgent() {
        return isAgent;
    }

    public void setIsAgent(Integer isAgent) {
        this.isAgent = isAgent;
    }

    public Long getAgentPackageId() {
        return agentPackageId;
    }

    public void setAgentPackageId(Long agentPackageId) {
        this.agentPackageId = agentPackageId;
    }
}
