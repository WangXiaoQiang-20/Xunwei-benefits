package com.xunwei.benefits.common.enums;

import com.xunwei.common.result.ResultCodeEnum;
import lombok.Getter;

/**
 * 只发短信下单结果。
 * <p>
 * 每个结果绑定一个统一返回码，枚举名进 data、中文提示进 msg，
 * 前端按枚举名分支展示，不再匹配服务端拼出来的字符串。
 */
@Getter
public enum CreateOrderOnlySmsResultEnum {

    SMS_SENT(ResultCodeEnum.SUCCESS, "短信已发送"),
    ORDER_ALREADY_EXISTS(ResultCodeEnum.SUCCESS, "订单已存在，未重复发送"),
    CHANNEL_NOT_FOUND(ResultCodeEnum.CHANNEL_NOT_FOUND, "渠道不存在"),
    CHANNEL_DISABLED(ResultCodeEnum.CHANNEL_DISABLED, "渠道不可用"),
    SKU_NOT_FOUND(ResultCodeEnum.SKU_NOT_FOUND, "渠道商品不存在"),
    SKU_TYPE_NOT_TPP(ResultCodeEnum.PARAMS_ERROR, "商品类型不符"),
    ORDER_INIT_FAILED(ResultCodeEnum.FAIL, "订单初始化失败");

    private final ResultCodeEnum resultCode;
    private final String msg;

    CreateOrderOnlySmsResultEnum(ResultCodeEnum resultCode, String msg) {
        this.resultCode = resultCode;
        this.msg = msg;
    }
}
