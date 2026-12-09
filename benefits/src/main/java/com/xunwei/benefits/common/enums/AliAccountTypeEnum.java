package com.xunwei.benefits.common.enums;

/**
 * 阿里账号类型。
 */
public enum AliAccountTypeEnum {

    TPP(1, "tpp"),
    DAMAI(2, "damai");

    private final int code;
    private final String msg;

    AliAccountTypeEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

    public static AliAccountTypeEnum getByCode(int code) {
        for (AliAccountTypeEnum type : AliAccountTypeEnum.values()) {
            if (type.getCode() == code) {
                return type;
            }
        }
        return null;
    }
}
