package com.xunwei.benefits.common.vo;

import lombok.Data;

/**
 * 渠道商品基础信息（由 yjf-order 系统返回）。
 */
@Data
public class ChannelBaseProductVo {

    private Long id;

    private Long channelId;

    private String itemId;

    private String itemName;

    private Integer status;

    private Long price;

    private String description;
}
