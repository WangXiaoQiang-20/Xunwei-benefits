package com.xunwei.benefits.modules.order.dto;

import lombok.Data;

/**
 * 订单撤销请求。
 */
@Data
public class OrderCancelRequest {

    /** 主订单号 */
    private String outTradeSn;

    /** 子订单号，为空时撤销该主订单下的全部子订单 */
    private String subOutTradeSn;
}
