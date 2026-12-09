package com.xunwei.benefits.common.enums;

/**
 * @Author: wxq
 * @Date: 2026/11/30 17:08
 * @Description:
 */
public enum SmsSwitchEnum {
    NOT_SEND(0, "不发送"),
    SEND(1, "发送");

    private final int code;
    private final String msg;

    SmsSwitchEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }
}
