package com.xunwei.benefits.common.enums;

public enum ChannelStatusEnum {

    DISABLED(0, "禁用"),
    ENABLE(1, "启用");

    private final Integer code;
    private final String msg;

    ChannelStatusEnum(int code, String msg) {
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
