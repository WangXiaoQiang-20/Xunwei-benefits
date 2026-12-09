package com.xunwei.benefits.modules.benefit.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xunwei.benefits.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 阿里权益核销回调记录。
 * <p>
 * 表：ali_equity_callback
 * <p>
 * 注意：表名保留历史的 equity 写法，不改表结构（改名涉及历史数据和对方系统），
 * 只把 Java 层的命名统一成 benefit。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("ali_equity_callback")
public class AliBenefitCallback extends BaseEntity {

    /** taopiaopiao / damai */
    private String appKey;

    /** 外部业务 ID，对应子订单号 */
    private String outBizId;

    private String voucherId;

    private String status;

    private String consumeNodeId;

    private String consumeNodeName;

    private String changeTime;

    private String sign;

    private Long timestamp;

    /** 完整回调报文，留档用于排查 */
    private String fullParams;

    /** 0 未处理，1 已处理 */
    private Integer processStatus;
}
