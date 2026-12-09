package com.xunwei.benefits.modules.tuiliu.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xunwei.benefits.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * 推流获客上报记录。
 * <p>
 * 表：tuiliu_report
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("tuiliu_report")
public class TuiliuReport extends BaseEntity {

    private Long channelId;

    private String sku;

    private String flowId;

    private String phone;

    /** 获客成功时间 */
    private Date pushTime;

    private Date receiveTime;

    /** null 待校验，0 未下单，1 已下单 */
    private Integer isOrdered;

    private Date checkTime;

    /** 0 未回推，1 成功，2 失败 */
    private Integer callbackStatus;

    private Date callbackTime;

    private Integer callbackRetryCount;

    private String errorMessage;
}
