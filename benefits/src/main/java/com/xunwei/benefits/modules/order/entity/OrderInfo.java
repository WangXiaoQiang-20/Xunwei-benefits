package com.xunwei.benefits.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xunwei.benefits.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * 主订单。
 * <p>
 * 表：order_info
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("order_info")
public class OrderInfo extends BaseEntity {

    /** 渠道侧订单号 */
    private String outTradeSn;

    /** 渠道侧订单日期 */
    private String outTradeDate;

    private String mobile;

    private Long channelId;

    /** 渠道商品编码 */
    private String channelSku;

    private String channelSkuName;

    /** 购买数量 */
    private Integer count;

    /** 应发码总数 */
    private Integer itemNum;

    /** 已发码数量 */
    private Integer deliveryNum;

    /** 订单状态，见 OrderStatusEnum */
    private Integer status;

    /** 省份 ID */
    private Integer provinceId;

    private Integer amount;

    /** 是否限制过期，见 ChannelExpireLimitEnum */
    private Integer expireLimit;

    private Date expireDate;

    /** 内部订单号 */
    private String orderCode;

    /** 业务类型，见 OrderBizTypeEnum */
    private Integer orderBizType;

    /** 原订单号，补发场景使用 */
    private String originalOutOrderSn;
}
