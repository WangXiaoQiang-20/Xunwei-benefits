package com.xunwei.common.result;

import lombok.Getter;

/**
 * 统一返回码。
 * <p>
 * 沿用旧项目的编码规则（5 位字符串），避免前端和渠道方适配新协议。
 * 网关与业务服务共用这份码表，新增码值请续在后面，不要复用历史码。
 */
@Getter
public enum ResultCodeEnum {

    SUCCESS("00000", "成功"),
    FAIL("10001", "失败"),
    SYS_ERROR("10002", "系统错误"),
    PARAMS_ERROR("10003", "参数错误"),
    TOKEN_ERROR("10006", "未实名"),
    MOBILE_FORMAT_ERROR("10007", "手机号格式错误"),
    UNAUTHORIZED("10008", "未授权"),
    ORDER_NOT_FOUND("10009", "订单不存在"),
    SKU_NOT_FOUND("10010", "渠道商品不存在"),
    CHANNEL_NOT_FOUND("10011", "渠道不存在"),
    CHANNEL_DISABLED("10012", "渠道不可用");

    private final String code;
    private final String msg;
    ResultCodeEnum(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }

}
