package com.xunwei.benefits.common.vo;

import lombok.Data;

/**
 * 渠道商品。
 */
@Data
public class ChannelSkuVo {

    private Long id;
    /** 渠道 编号*/
    private Long channelNo;

    /** 渠道商品编码，如 TPP0009_NX_CMCC */
    private String sku;

    private String skuName;

    /** skuType=1 淘票票，2 大麦，见 SkuTypeEnum */
    private Integer skuType;

    private Integer status;

    /** 产品类型，见 ProductTypeEnum 1点播 2包月 */
    private Integer productType;

    private Integer smsSwitch; // 0 不发送，1 发送

    private String smsSignature;
}
