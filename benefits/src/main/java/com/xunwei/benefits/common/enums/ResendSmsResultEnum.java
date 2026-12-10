package com.xunwei.benefits.common.enums;

import com.xunwei.common.result.ResultCodeEnum;
import lombok.Getter;

/**
 * 重发短信结果。
 * <p>
 * 每个结果绑定一个统一返回码，枚举名进 data、中文提示进 msg，
 * 前端按枚举名分支展示，不再匹配服务端拼出来的字符串。
 */
@Getter
public enum ResendSmsResultEnum {

    SMS_SENT(ResultCodeEnum.SUCCESS, "短信已发送"),
    ORDER_NOT_FOUND(ResultCodeEnum.ORDER_NOT_FOUND, "订单不存在"),
    SKU_NOT_FOUND(ResultCodeEnum.SKU_NOT_FOUND, "渠道商品不存在"),
    STATUS_NOT_ALLOW(ResultCodeEnum.FAIL, "订单状态不符，短信未发送");

    private final ResultCodeEnum resultCode;
    private final String msg;

    ResendSmsResultEnum(ResultCodeEnum resultCode, String msg) {
        this.resultCode = resultCode;
        this.msg = msg;
    }
}
