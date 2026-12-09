package com.xunwei.benefits.modules.order.controller;

import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.common.result.ApiResponse;
import com.xunwei.benefits.common.dto.CreateOrderRequest;
import com.xunwei.benefits.common.enums.ChannelStatusEnum;
import com.xunwei.common.result.ResultCodeEnum;
import com.xunwei.benefits.common.util.EntitlementSignUtil;
import com.xunwei.benefits.common.util.ssl.SafeUtils;
import com.xunwei.benefits.common.vo.ChannelInfoVo;
import com.xunwei.benefits.modules.channel.service.ChannelService;
import com.xunwei.benefits.modules.order.entity.OrderInfo;
import com.xunwei.benefits.modules.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 渠道订单接口。
 * <p>
 * 路径保持 /order/**，与旧服务一致，渠道方不需要改配置。
 * 验签逻辑原样保留：渠道公钥从渠道信息里取，不同渠道用不同密钥。
 */
@Slf4j
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final ChannelService channelService;

    /**
     * 渠道下单（带省份）。
     * <p>
     * 旧接口 /order/orderApi（不带省份）已合并到这里：provinceId 不传时按 null 处理，
     * 保留了原来的签名校验字段集合，不传 provinceId 时签名需按旧规则计算。
     */
    @PostMapping("/orderApiWithProvince")
    public ApiResponse<JSONObject> orderApiWithProvince(@RequestBody JSONObject param) {
        String appId = param.getString("appId");
        String outTradeSn = param.getString("outTradeSn");
        String outTradeDate = param.getString("outTradeDate");
        String channelSku = param.getString("channelSku");
        String mobile = param.getString("mobile");
        Integer count = param.getInteger("count");
        Integer provinceId = param.getInteger("provinceId");
        String account = param.getString("account");
        String sign = param.getString("sign");
        // 请求体里含手机号和账号，只打关键字段并脱敏，不整体序列化
        log.info("下单请求 appId={} sn={} mobile={}", appId, outTradeSn, LogUtil.maskMobile(mobile));

        ChannelInfoVo channel = channelService.channelByAppId(appId);
        if (channel == null) {
            log.warn("渠道不存在 appId={} sn={}", appId, outTradeSn);
            return ApiResponse.fail(ResultCodeEnum.FAIL, "渠道不存在");
        }
        if (Objects.equals(ChannelStatusEnum.DISABLED.getCode(), channel.getStatus())) {
            log.warn("渠道不可用 channel={} appId={} sn={}", channel.getId(), appId, outTradeSn);
            return ApiResponse.fail(ResultCodeEnum.FAIL, "渠道不可用");
        }
        if (!verifyChannelSign(channel, appId, outTradeSn, outTradeDate, mobile,
                channelSku, count, provinceId, account, sign)) {
            log.warn("验签失败 appId={} sn={} channel={}", appId, outTradeSn, channel.getId());
            return ApiResponse.fail(ResultCodeEnum.FAIL, "签名错误");
        }

        return orderService.createOrder(outTradeSn, outTradeDate, mobile, channel,
                channelSku, count, provinceId, account);
    }



    /**
     * 补发短信。
     */
    @PostMapping("/resendSms")
    public ApiResponse<Void> resendSms(@RequestBody JSONObject param) {
        log.info("补发短信 sn={}", param.getString("outTradeSn"));
        return orderService.resendSms(param.getString("outTradeSn"));
    }


    /**
     * 权益后台创建订单。
     */
    @PostMapping("/createOrder")
    public ApiResponse<OrderInfo> createOrder(@RequestBody CreateOrderRequest request) {
        log.info("后台下单请求 sn={} appId={} mobile={}", request.getOutTradeSn(), request.getAppId(),
                LogUtil.maskMobile(request.getMobile()));
        if (!EntitlementSignUtil.verifySignature(request.getParams())) {
            log.warn("后台验签失败 sn={} appId={}", request.getOutTradeSn(), request.getAppId());
            return ApiResponse.fail(ResultCodeEnum.UNAUTHORIZED);
        }
        return orderService.createOrderForBackend(request);
    }

    /**
     * 权益后台任务订单补发。
     */
    @PostMapping("/resendOrder")
    public ApiResponse<Void> resendOrder(@RequestParam String outTradeSn) {
        log.info("订单补发 sn={}", outTradeSn);
        orderService.resendOrder(outTradeSn);
        return ApiResponse.ok();
    }

    /**
     * 只发短信不发货（淘票票专用）。
     */
    @PostMapping("/createOrderOnlySms")
    public ApiResponse<OrderInfo> createOrderOnlySms(@RequestBody CreateOrderRequest request) {
        log.info("只发短信请求 sn={} mobile={}", request.getOutTradeSn(), LogUtil.maskMobile(request.getMobile()));
        return orderService.createOrderOnlySms(request);
    }

    /**
     * 订单撤销。
     */
    @PostMapping("/orderCancel")
    public ApiResponse<Void> orderCancel(@RequestBody JSONObject param) {
        log.info("订单撤销 sn={} subSn={}", param.getString("outTradeSn"), param.getString("subOutTradeSn"));
        return orderService.orderCancel(param.getString("outTradeSn"), param.getString("subOutTradeSn"));
    }



    /**
     * 渠道验签。
     * <p>
     * 参与签名的字段与旧实现逐一对齐，顺序和是否含 null 都会影响验签结果，
     * 这里刻意用同样的 HashMap 组装方式，不改成 TreeMap 排序。
     */
    private boolean verifyChannelSign(ChannelInfoVo channel, String appId, String outTradeSn,
                                      String outTradeDate, String mobile, String channelSku,
                                      Integer count, Integer provinceId, String account, String sign) {
        if (sign == null) {
            return false;
        }
        Map<String, Object> signSource = new HashMap<>();
        signSource.put("appId", appId);
        signSource.put("outTradeSn", outTradeSn);
        signSource.put("outTradeDate", outTradeDate);
        signSource.put("mobile", mobile);
        signSource.put("channelSku", channelSku);
        signSource.put("count", count);
        if (provinceId != null) {
            signSource.put("provinceId", provinceId);
        }
        if (account != null) {
            signSource.put("account", account);
        }
        signSource.put("sign", sign.replaceAll(" ", "+"));
        return SafeUtils.checkSignJson(signSource, channel.getPublicKey());
    }
}
