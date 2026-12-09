package com.xunwei.benefits.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xunwei.benefits.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 发货异常订单，手机号查不到淘宝/大麦账号时落一条，供人工补发。
 * <p>
 * 表：tpp_delivery_abnormal_order
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("tpp_delivery_abnormal_order")
public class TppDeliveryAbnormalOrder extends BaseEntity {

    private String outTradeSn;

    private Long channelId;

    private String mobile;

    private Integer status;
}
