package com.xunwei.benefits.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xunwei.benefits.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 券码明细，记录每次接口返回的原始券信息。
 * <p>
 * 表：order_item_tpp
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("order_item_tpp")
public class OrderItemTpp extends BaseEntity {

    private String outTradeSn;

    private String subOutTradeSn;

    private Long channelId;

    private String rewardTitle;

    /** 奖励类型：1 淘票票，2 大麦 */
    private Integer rewardType;

    private Integer costPrice;

    private Integer rewardCount;

    private String rewardUnit;

    private String gmtExpire;
}
