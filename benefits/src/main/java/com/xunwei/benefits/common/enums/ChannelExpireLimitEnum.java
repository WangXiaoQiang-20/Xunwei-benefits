package com.xunwei.benefits.common.enums;

/**
 * 渠道是否限制订单过期时间。
 */
public enum ChannelExpireLimitEnum {

    EXPIRE_NOT_LIMIT(0, "无过期限制"),
    EXPIRE_LIMIT(1, "过期限制");

    private final Integer code;
    private final String msg;

    ChannelExpireLimitEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public Integer getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }
}
