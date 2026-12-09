package com.xunwei.benefits.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xunwei.benefits.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 子订单（每个券码一行）。
 * <p>
 * 表：order_item
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("order_item")
public class OrderItem extends BaseEntity {

    private String outTradeSn;

    private String outTradeDate;

    /** 子订单号，格式：orderCode + 序号 + yjfSkuId + 序号 */
    private String subOutTradeSn;

    private Long channelId;

    private String skuSn;

    private String skuName;

    /** 供货商：7 淘票票，9 大麦 */
    private Integer partner;

    private String mobile;

    /** 实际发放的淘宝/大麦账号 */
    private String rechargeAccount;

    private String rechargeAccountName;

    /** 券码 */
    private String coupon;

    private String sendTime;

    private String expireTime;

    /** 状态，见 OrderItemStatusEnum */
    private Integer status;

    private Integer incomAmount;

    private Integer amount;
}
