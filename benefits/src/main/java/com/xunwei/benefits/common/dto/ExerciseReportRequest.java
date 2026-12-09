package com.xunwei.benefits.common.dto;

import lombok.Data;

/**
 * 电信（CTCC）行销结果回传请求。
 */
@Data
public class ExerciseReportRequest {

    /** 渠道 appId */
    private String appId;

    /** 主订单号 */
    private String orderId;

    /** 子订单号，作为行权订单号 */
    private String outExerciseOrderId;

    private String mobile;

    /** 权益名称 */
    private String exerciseCommodityName;

    /** 权益内容，一般放券码 */
    private String exerciseCommodityInfo;

    /** 使用时间 */
    private String useTime;

    private String remark;
}
