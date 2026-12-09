package com.xunwei.benefits.common.dto;

import lombok.Data;

/**
 * 推流上报请求。
 */
@Data
public class TuiliuReportRequest {

    /** 推流公司内部任务流 ID */
    private String flowId;

    /** 商品 SKU */
    private String sku;

    /** 用户手机号（11 位纯数字） */
    private String phone;

    /** 获客成功时间，格式 yyyy-MM-dd HH:mm:ss */
    private String pushTime;
}
