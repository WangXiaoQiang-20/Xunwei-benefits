package com.xunwei.benefits.common.enums;

import lombok.Getter;

/**
 * 主订单状态。
 * <p>
 * code 值直接对应 order_info.status，不可随意改动。
 */
@Getter
public enum OrderStatusEnum {

    ORDER_STATUS_INIT(0, "初始化"),
    ORDER_STATUS_INCOMPLETE(1, "未下单"),
    ORDER_STATUS_COMPLETE(2, "已下单"),
    ORDER_STATUS_CANCELLATION(3, "已作废"),
    ORDER_STATUS_REFUND(4, "已补发"),
    ORDER_STATUS_LIMIT_COUNT(5, "数量超限");

    private final Integer code;
    private final String msg;

    OrderStatusEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

}
