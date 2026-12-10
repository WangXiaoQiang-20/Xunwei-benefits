package com.xunwei.benefits.common.enums;

import com.xunwei.common.result.ResultCodeEnum;
import lombok.Getter;

/**
 * 补发订单结果。
 * <p>
 * 每个结果绑定一个统一返回码，枚举名进 data、中文提示进 msg，
 * 前端按枚举名分支展示，不再匹配服务端拼出来的字符串。
 */
@Getter
public enum ResendOrderResultEnum {

    RESEND_SUCCESS(ResultCodeEnum.SUCCESS, "补发完成"),
    ORDER_NOT_FOUND(ResultCodeEnum.ORDER_NOT_FOUND, "原订单不存在，无法补发"),
    STATUS_NOT_ALLOW(ResultCodeEnum.PARAMS_ERROR, "订单状态不符，无法补发"),
    CHANNEL_NOT_FOUND(ResultCodeEnum.CHANNEL_NOT_FOUND, "渠道不存在"),
    SKU_NOT_FOUND(ResultCodeEnum.SKU_NOT_FOUND, "渠道商品不存在"),
    ORDER_INIT_FAILED(ResultCodeEnum.FAIL, "订单初始化失败"),
    DELIVERY_FAILED(ResultCodeEnum.FAIL, "补发失败"),
    ORDER_ALREADY_EXISTS(ResultCodeEnum.FAIL, "补发订单已存在，无法补发");

    private final ResultCodeEnum resultCode;
    private final String msg;

    ResendOrderResultEnum(ResultCodeEnum resultCode, String msg) {
        this.resultCode = resultCode;
        this.msg = msg;
    }
}
