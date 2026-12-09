package com.xunwei.benefits.common.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 权益后台创建订单请求。
 */
@Data
public class CreateOrderRequest {

    /** 渠道 appId */
    private String appId;

    /** 商户订单号 */
    @NotBlank(message = "outTradeSn 不能为空")
    private String outTradeSn;

    /** 订单日期 */
    private LocalDateTime outTradeDate;

    /** 渠道商品编码 */
    private String channelSku;

    /** 手机号 */
    @NotBlank(message = "mobile 不能为空")
    private String mobile;

    /** 数量 */
    private Integer count;

    /** 省份 ID */
    private Integer provinceId;

    /** 订单业务类型，见 OrderBizTypeEnum */
    private Integer orderBizType;

    /** 原订单号，补发场景使用 */
    private String originalOutOrderSn;

    /** 签名 */
    private String sign;

    /**
     * 参与验签的字段集合。
     * <p>
     * 注意：这里刻意保持与旧实现完全一致的字段顺序和取值方式，
     * 否则线上渠道的签名会对不上。
     */
    @JsonIgnore
    public Map<String, String> getParams() {
        Map<String, String> params = new HashMap<>();
        params.put("appId", appId);
        params.put("outTradeSn", outTradeSn);
        params.put("outTradeDate", outTradeDate.toString());
        params.put("channelSku", channelSku);
        params.put("mobile", mobile);
        params.put("count", count.toString());
        params.put("provinceId", provinceId.toString());
        params.put("orderBizType", orderBizType.toString());
        params.put("originalOutOrderSn", originalOutOrderSn);
        params.put("sign", sign);
        return params;
    }
}
