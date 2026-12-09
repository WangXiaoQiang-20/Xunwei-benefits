package com.xunwei.benefits.modules.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xunwei.benefits.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 淘票票/大麦活动配置，含奖池 ID 与库存。
 * <p>
 * 表：ali_spead_info
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("ali_spead_info")
public class TppSpeadInfo extends BaseEntity {

    private String skuSn;

    private String skuName;

    /** 阿里侧活动（奖池）ID */
    private String spreadId;

    private Integer stockNum;
}
