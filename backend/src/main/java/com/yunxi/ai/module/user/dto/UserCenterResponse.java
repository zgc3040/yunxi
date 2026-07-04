package com.yunxi.ai.module.user.dto;

import com.yunxi.ai.module.auth.dto.UserSummaryResponse;

import java.util.List;

public class UserCenterResponse {

    private UserSummaryResponse user;
    private List<ProfileMenuResponse> menus;
    private AgentCenterResponse agent;

    public UserSummaryResponse getUser() {
        return user;
    }

    public void setUser(UserSummaryResponse user) {
        this.user = user;
    }

    public List<ProfileMenuResponse> getMenus() {
        return menus;
    }

    public void setMenus(List<ProfileMenuResponse> menus) {
        this.menus = menus;
    }

    public AgentCenterResponse getAgent() {
        return agent;
    }

    public void setAgent(AgentCenterResponse agent) {
        this.agent = agent;
    }
}
