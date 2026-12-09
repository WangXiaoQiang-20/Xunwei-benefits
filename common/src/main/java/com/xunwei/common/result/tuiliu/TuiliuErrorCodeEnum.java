package com.xunwei.common.result.tuiliu;

/**
 * 推流上报业务错误码。
 * <p>
 * 这里的 code 会原样返回给推流公司，改动需与对方同步。
 */
public enum TuiliuErrorCodeEnum {

    SUCCESS(0, "接收成功"),
    SIGN_VERIFY_FAIL(1001, "签名验证失败"),
    TIMESTAMP_TIMEOUT(1002, "请求时间戳超时"),
    PHONE_FORMAT_ERROR(1003, "手机号格式错误"),
    DUPLICATE_REPORT(1004, "重复上报"),
    PARAM_INVALID(1005, "参数无效"),
    CHANNEL_NOT_FOUND(1006, "渠道不存在"),
    SYSTEM_ERROR(9999, "系统异常");

    private final Integer code;
    private final String message;

    TuiliuErrorCodeEnum(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
