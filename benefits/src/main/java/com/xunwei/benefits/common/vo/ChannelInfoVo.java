package com.xunwei.benefits.common.vo;

import lombok.Data;

/**
 * 渠道信息。
 */
@Data
public class ChannelInfoVo {

    private Long id;

    private String appId;

    private String appName;

    /** 私钥 */
    private String privateKey;

    /** 公钥，用于验签 */
    private String publicKey;

    /** 状态，0 不可用 1 可用 */
    private Integer status;
}
