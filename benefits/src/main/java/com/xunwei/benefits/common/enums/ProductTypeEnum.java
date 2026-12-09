package com.xunwei.benefits.common.enums;

/**
 * @Author: wxq
 * @Date: 2026/12/1 16:54
 * @Description:
 */
public enum ProductTypeEnum {

    ON_DEMAND(1, "点播"),
    MONTHLY_SUBSCRIPTION(2, "包月");

    private Integer code;
    private String desc;

    ProductTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public Integer getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
