package com.xunwei.common.result.ali;

/**
 * 阿里权益核销回调约定码。
 * <p>
 * 原样返回给阿里侧，改动需与对方同步；注意 code 是字符串，
 * 与推流接口的 Integer 码表、内部 ResultCodeEnum 的 5 位码都不是同一套。
 */
public enum AliNotifyCodeEnum {

    SUCCESS("0", "成功"),
    PARAM_INVALID("1", "参数不合法"),
    SIGN_VERIFY_FAIL("1001", "签名错误"),
    SYSTEM_ERROR("9999", "系统异常");

    private final String code;
    private final String msg;

    AliNotifyCodeEnum(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public String getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }
}
