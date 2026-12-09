package com.xunwei.benefits.modules.order.consumer;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.client.ChannelOrderClient;
import com.xunwei.benefits.common.dto.ExerciseReportRequest;
import com.xunwei.benefits.common.enums.MqConstants;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.benefits.common.mq.MqMessageHandler;
import com.xunwei.benefits.common.util.DateUtils;
import com.xunwei.benefits.common.vo.ChannelInfoVo;
import com.xunwei.benefits.modules.channel.service.ChannelService;
import com.xunwei.benefits.modules.order.entity.OrderItem;
import com.xunwei.benefits.modules.order.mapper.OrderItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 电信（CTCC）行销回调处理器。
 * <p>
 * 旧实现是 Spring 进程内事件（CtccCallbackEvent + @EventListener），
 * 服务一重启事件就丢了，也没有重试。改成 MQ 后消息会持久化，
 * 消费失败还能重投。
 * <p>
 * 这里只负责「把已发放的券码回传给电信」，不做其他业务判断。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CtccCallbackHandler implements MqMessageHandler {

    private final OrderItemMapper orderItemMapper;
    private final ChannelService channelService;
    private final ChannelOrderClient channelOrderClient;

    @Override
    public String tag() {
        return MqConstants.TAG_CTCC_CALLBACK;
    }

    @Override
    public void handle(String payload) {
        long start = System.currentTimeMillis();
        JSONObject message = JSON.parseObject(payload);
        String outTradeSn = message.getString("outTradeSn");
        String appId = message.getString("appId");
        Long channelId = message.getLong("channelId");

        log.info("电信回调开始 sn={} channel={} appId={}", outTradeSn, channelId, appId);

        ChannelInfoVo channelInfo = channelService.channelByAppId(appId);
        if (channelInfo == null) {
            log.warn("渠道不存在，丢弃 sn={} appId={}", outTradeSn, appId);
            return;
        }

        List<OrderItem> items = orderItemMapper.selectByOutTradeSn(channelId, outTradeSn, null);
        if (items == null || items.isEmpty()) {
            log.warn("无子订单，丢弃 sn={} channel={}", outTradeSn, channelId);
            return;
        }

        int success = 0;
        int skipped = 0;
        int failed = 0;
        for (OrderItem item : items) {
            if (!StringUtils.hasText(item.getCoupon())) {
                skipped++;
                log.debug("无券码跳过 subSn={}", item.getSubOutTradeSn());
                continue;
            }
            long itemStart = System.currentTimeMillis();
            try {
                ExerciseReportRequest request = buildRequest(item, channelInfo);
                String response = channelOrderClient.reportExerciseResult(JSON.toJSONString(request));
                success++;
                log.info("回传完成 subSn={} 耗时={}ms 响应={}", item.getSubOutTradeSn(),
                        System.currentTimeMillis() - itemStart, LogUtil.briefBody(response));
            } catch (Exception e) {
                failed++;
                // 单条失败不影响其他子订单，抛出去交给 MQ 重试会导致重复回传，这里记录即可
                log.error("子订单回传失败 subSn={} 耗时={}ms", item.getSubOutTradeSn(),
                        System.currentTimeMillis() - itemStart, e);
            }
        }
        log.info("电信回调结束 sn={} ok/skip/fail={} 耗时={}ms", outTradeSn,
                success + "/" + skipped + "/" + failed, System.currentTimeMillis() - start);
    }

    private ExerciseReportRequest buildRequest(OrderItem item, ChannelInfoVo channelInfo) {
        ExerciseReportRequest request = new ExerciseReportRequest();
        request.setAppId(channelInfo.getAppId());
        request.setOrderId(item.getOutTradeSn());
        request.setOutExerciseOrderId(item.getSubOutTradeSn());
        request.setMobile(item.getMobile());
        request.setExerciseCommodityName(item.getSkuName());
        request.setExerciseCommodityInfo(buildCommodityInfo(item));
        request.setUseTime(StringUtils.hasText(item.getSendTime())
                ? item.getSendTime()
                : DateUtils.getNowYYYYMMDDHHmmss1());
        request.setRemark("");
        return request;
    }

    private String buildCommodityInfo(OrderItem item) {
        if (StringUtils.hasText(item.getCoupon())) {
            return item.getCoupon();
        }
        return StringUtils.hasText(item.getOutTradeSn()) ? item.getSkuName() : "";
    }
}
