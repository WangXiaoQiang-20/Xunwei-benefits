package com.xunwei.benefits.common.enums;

/**
 * 渠道商品类型：决定走淘票票还是大麦的发货逻辑。
 */
public enum SkuTypeEnum {

    TPP(1, "淘票票"),
    DAMAI(2, "大麦");

    private final int code;
    private final String name;

    SkuTypeEnum(int code, String name) {
        this.code = code;
        this.name = name;
    }

    public int getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public static String getNameByCode(int code) {
        for (SkuTypeEnum skuTypeEnum : SkuTypeEnum.values()) {
            if (skuTypeEnum.getCode() == code) {
                return skuTypeEnum.getName();
            }
        }
        return null;
    }

}
