package com.douyin.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),

    PARAM_ERROR(400, "参数错误"),
    PARAM_MISSING(40001, "缺少必填参数"),
    PARAM_TYPE_ERROR(40002, "参数类型错误"),
    PARAM_VALIDATE_ERROR(40003, "参数校验失败"),

    UNAUTHORIZED(401, "未授权"),
    TOKEN_EXPIRED(40101, "令牌已过期"),
    TOKEN_INVALID(40102, "无效的令牌"),

    FORBIDDEN(403, "禁止访问"),
    PERMISSION_DENIED(40301, "权限不足"),

    NOT_FOUND(404, "资源不存在"),

    RATE_LIMIT_EXCEEDED(429, "请求过于频繁，请稍后再试"),

    BUSINESS_ERROR(600, "业务异常"),
    DATA_NOT_EXIST(60001, "数据不存在"),
    DATA_ALREADY_EXIST(60002, "数据已存在"),
    DATA_INTEGRITY_VIOLATION(60003, "数据完整性约束违反"),

    SYSTEM_ERROR(500, "系统异常"),
    DATABASE_ERROR(50001, "数据库异常"),
    REDIS_ERROR(50002, "缓存服务异常"),
    NETWORK_ERROR(50003, "网络异常");

    private final int code;
    private final String msg;
}
