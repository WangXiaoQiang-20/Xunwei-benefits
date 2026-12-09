package com.xunwei.benefits.modules.tuiliu.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xunwei.benefits.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 推流公司接入配置。
 * <p>
 * 表：tuiliu_channel
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("tuiliu_channel")
public class TuiliuChannel extends BaseEntity {

    private String channelName;

    private String appId;

    /** 用于 X-Sign 验签 */
    private String appSecret;

    /** 回推地址 */
    private String callbackUrl;

    /** 0 禁用，1 启用 */
    private Integer status;

    /** 签名有效期（秒） */
    private Integer signTimeout;

    private Integer maxRetryCount;

    private String remark;
}
