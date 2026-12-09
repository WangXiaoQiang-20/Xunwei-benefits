package com.xunwei.benefits.common.vo;

import lombok.Data;

/**
 * 渠道商品对应的发货权益项。
 */
@Data
public class SkuItemVo {

    private long id;

    private String skuName;

    private String skuSn;

    /** 该 SKU 的发码数量 */
    private int count;

    private Integer price;

    private Integer costPrice;

    /** 供货商：7 淘票票，9 大麦 */
    private int partner;
}
