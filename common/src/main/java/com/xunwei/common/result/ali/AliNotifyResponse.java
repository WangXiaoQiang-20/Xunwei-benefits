package com.xunwei.common.result.ali;

import lombok.Data;

/**
 * 阿里权益核销回调响应。
 * <p>
 * 对外协议：只有 code / msg 两段、code 是阿里约定的字符串码，
 * 与统一返回体 {@code ApiResponse} 不通用。回调失败阿里侧会持续重推，改动需先与对方确认。
 */
@Data
public class AliNotifyResponse {

    private String code;

    private String msg;

    public AliNotifyResponse() {
    }

    public AliNotifyResponse(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public static AliNotifyResponse of(AliNotifyCodeEnum codeEnum) {
        return new AliNotifyResponse(codeEnum.getCode(), codeEnum.getMsg());
    }
}
