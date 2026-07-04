package com.yunxi.ai.common.api;

public enum ErrorCode {

    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "请先登录"),
    FORBIDDEN(403, "没有权限访问"),
    NOT_FOUND(404, "资源不存在"),
    TOO_MANY_REQUESTS(429, "请求过于频繁"),
    INTERNAL_ERROR(500, "系统繁忙，请稍后再试"),

    USER_NOT_FOUND(10001, "用户不存在"),
    USER_DISABLED(10002, "账号已被禁用"),
    USERNAME_EXISTS(10003, "用户名已存在"),
    PASSWORD_ERROR(10004, "用户名或密码错误"),
    CAPTCHA_ERROR(10005, "图形验证码错误或已过期"),

    AI_TOOL_NOT_FOUND(20001, "AI 工具不存在"),
    AI_GENERATE_FAILED(20002, "AI 生成失败"),
    GENERATE_COUNT_NOT_ENOUGH(20003, "剩余生成次数不足");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
