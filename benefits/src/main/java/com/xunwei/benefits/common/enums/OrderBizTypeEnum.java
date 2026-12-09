package com.xunwei.benefits.common.enums;

public enum OrderBizTypeEnum {

    ORDER_BIZ_TYPE_0(0, "普通订单"),
    ORDER_BIZ_TYPE_1(1, "补发订单"),
    ORDER_BIZ_TYPE_2(2, "手动触发订单"),
    ORDER_BIZ_TYPE_3(3, "测试订单");

    private final int code;
    private final String msg;

    OrderBizTypeEnum(int code, String msg) {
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
