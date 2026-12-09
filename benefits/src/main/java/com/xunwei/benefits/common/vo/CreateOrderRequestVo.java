package com.xunwei.benefits.common.vo;

import lombok.Data;

/**
 * 订单初始化入参。
 */
@Data
public class CreateOrderRequestVo {

    private String outTradeSn;

    private String outTradeDate;

    private ChannelInfoVo channelInfo;

    private String mobile;

    private Integer areaId;

    private String channelSku;

    private String channelSkuName;

    private Integer count;

    private Integer orderBizType;

    private String originalOutOrderSn;
}
