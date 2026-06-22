package com.yunxi.one.platform;

public class CustomerServiceView {

    private final String title;
    private final String description;
    private final String qrcodeUrl;
    private final String wechat;
    private final String phone;
    private final String email;

    public CustomerServiceView(String title, String description, String qrcodeUrl,
                               String wechat, String phone, String email) {
        this.title = title;
        this.description = description;
        this.qrcodeUrl = qrcodeUrl;
        this.wechat = wechat;
        this.phone = phone;
        this.email = email;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getQrcodeUrl() {
        return qrcodeUrl;
    }

    public String getWechat() {
        return wechat;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }
}
