package com.xunwei.benefits.modules.benefit.service;

import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.common.enums.OrderItemStatusEnum;
import com.xunwei.benefits.common.log.CostLog;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.benefits.common.util.SignUtils;
import com.xunwei.common.result.ali.AliNotifyCodeEnum;
import com.xunwei.common.result.ali.AliNotifyResponse;
import com.xunwei.benefits.modules.benefit.entity.AliBenefitCallback;
import com.xunwei.benefits.modules.benefit.mapper.AliBenefitCallbackMapper;
import com.xunwei.benefits.modules.order.mapper.OrderItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 阿里权益核销回调。
 * <p>
 * 从旧 NotifyController 搬过来的，逻辑顺序保持不变：
 * 校验 appKey → 验签 → 落库留档 → 更新子订单为已核销。
 * <p>
 * 返回码是跟阿里约定好的（0 成功 / 1 参数错 / 1001 签名错），不能改。
 * <p>
 * 日志规范：回调报文里含 voucherId（券码），INFO 只打脱敏后的关键字段，
 * 完整报文落库到 ali_benefit_callback.full_params，需要时从库里查，不进日志文件。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliBenefitCallbackService {

    private static final String APP_KEY_TPP = "taopiaopiao";
    private static final String APP_KEY_DAMAI = "damai";

    private final AliBenefitCallbackMapper callbackMapper;
    private final OrderItemMapper orderItemMapper;

    @Value("${ali.api.appSecret:}")
    private String aliAppSecret;

    /**
     * 处理核销回调。
     */
    @CostLog("阿里核销回调")
    public AliNotifyResponse handleCallback(JSONObject param) {
        log.info("核销回调收到 outBizId={} voucherId={} status={}", param.getString("outBizId"),
                LogUtil.maskCoupon(param.getString("voucherId")), param.getString("status"));
        // 完整报文只在 DEBUG 输出，线上靠 full_params 字段回溯
        log.debug("核销回调报文 body={}", param.toJSONString());

        String appKey = param.getString("appKey");
        if (!APP_KEY_TPP.equals(appKey) && !APP_KEY_DAMAI.equals(appKey)) {
            log.warn("appKey非法 appKey={} outBizId={}", appKey, param.getString("outBizId"));
            return AliNotifyResponse.of(AliNotifyCodeEnum.PARAM_INVALID);
        }
        String appSecret = aliAppSecret;

        String outBizId = param.getString("outBizId");
        String voucherId = param.getString("voucherId");
        String status = param.getString("status");
        String consumeNodeId = param.getString("consumeNodeId");
        String consumeNodeName = param.getString("consumeNodeName");
        String changeTime = param.getString("changeTime");
        String sign = param.getString("sign");
        Long timestamp = param.getLong("timestamp");

        Map<String, Object> signParams = new HashMap<>();
        signParams.put("appKey", appKey);
        signParams.put("timestamp", timestamp);
        signParams.put("outBizId", outBizId);
        signParams.put("voucherId", voucherId);
        signParams.put("status", status);
        if (StringUtils.hasText(consumeNodeId)) {
            signParams.put("consumeNodeId", consumeNodeId);
        }
        if (StringUtils.hasText(consumeNodeName)) {
            signParams.put("consumeNodeName", consumeNodeName);
        }
        signParams.put("changeTime", changeTime);

        String expectSign = SignUtils.getSign(signParams, appSecret);
        if (!StringUtils.hasText(appSecret) || !Objects.equals(expectSign, sign)) {
            log.warn("核销验签失败 appKey={} outBizId={} secret已配置={}",
                    appKey, outBizId, StringUtils.hasText(appSecret));
            return AliNotifyResponse.of(AliNotifyCodeEnum.SIGN_VERIFY_FAIL);
        }

        AliBenefitCallback callback = new AliBenefitCallback();
        callback.setAppKey(appKey);
        callback.setOutBizId(outBizId);
        callback.setVoucherId(voucherId);
        callback.setStatus(status);
        callback.setConsumeNodeId(consumeNodeId);
        callback.setConsumeNodeName(consumeNodeName);
        callback.setChangeTime(changeTime);
        callback.setSign(sign);
        callback.setTimestamp(timestamp);
        callback.setFullParams(param.toJSONString());
        callback.setProcessStatus(0);
        callback.setCreateTime(new Date());
        callback.setUpdateTime(new Date());
        callback.setIsDelete(0);
        callbackMapper.insert(callback);

        // 约定：只要回调到达即视为核销成功
        int rows = orderItemMapper.updateStatusByOutBizId(outBizId, voucherId,
                OrderItemStatusEnum.ORDER_STATUS_COMPLETE.getCode());
        if (rows == 0) {
            // 更新 0 行通常是子订单号或券码对不上，必须能在日志里一眼看出来
            log.warn("未匹配子订单 outBizId={} voucherId={}", outBizId, LogUtil.maskCoupon(voucherId));
        } else {
            log.info("核销完成 outBizId={} voucherId={} rows={}", outBizId, LogUtil.maskCoupon(voucherId), rows);
        }
        return AliNotifyResponse.of(AliNotifyCodeEnum.SUCCESS);
    }
}
