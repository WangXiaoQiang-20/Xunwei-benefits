package com.xunwei.benefits.common.enums;

/**
 * @Author: wxq
 * @Date: 2026/12/1 13:11
 * @Description:
 */
public enum SmsTemplateEnum {
    SUCCESS("success"),
    NO_ACCOUNT("no-account"),
    SINGLE_ACCOUNT("single-account"),
    MULTI_ACCOUNT("multi-account"),
    TPP_OVER_LIMIT("tpp-over-limit"),
    DM_NEW_ACCOUNT("dm-new-account");

    private final String key;
    SmsTemplateEnum(String key) { this.key = key; }
    public String getKey() { return key; }
}
