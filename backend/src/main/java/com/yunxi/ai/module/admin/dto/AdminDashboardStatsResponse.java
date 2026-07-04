package com.yunxi.ai.module.admin.dto;

public class AdminDashboardStatsResponse {

    private long totalUsers;
    private long todayNewUsers;
    private long totalMembers;
    private long totalTools;
    private long totalGenerations;
    private long successGenerations;
    private long totalTokenUsage;

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getTodayNewUsers() {
        return todayNewUsers;
    }

    public void setTodayNewUsers(long todayNewUsers) {
        this.todayNewUsers = todayNewUsers;
    }

    public long getTotalMembers() {
        return totalMembers;
    }

    public void setTotalMembers(long totalMembers) {
        this.totalMembers = totalMembers;
    }

    public long getTotalTools() {
        return totalTools;
    }

    public void setTotalTools(long totalTools) {
        this.totalTools = totalTools;
    }

    public long getTotalGenerations() {
        return totalGenerations;
    }

    public void setTotalGenerations(long totalGenerations) {
        this.totalGenerations = totalGenerations;
    }

    public long getSuccessGenerations() {
        return successGenerations;
    }

    public void setSuccessGenerations(long successGenerations) {
        this.successGenerations = successGenerations;
    }

    public long getTotalTokenUsage() {
        return totalTokenUsage;
    }

    public void setTotalTokenUsage(long totalTokenUsage) {
        this.totalTokenUsage = totalTokenUsage;
    }
}
