package com.xunwei.benefits.modules.order.consumer;

import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.benefits.common.log.TraceIdFilter;
import com.xunwei.benefits.common.mq.MqMessageHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MQ 消费入口，benefits.mq.enabled=true 时生效。
 * <p>
 * 按 tag 分发到对应处理器，业务逻辑不写在消费者里，便于本地降级时复用同一套 handler。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "benefits.mq.enabled", havingValue = "true")
@RocketMQMessageListener(
        topic = "${benefits.mq.topic:benefit_topic}",
        consumerGroup = "${benefits.mq.consumer-group:benefit-consumer-group}",
        selectorExpression = "*"
)
public class BenefitMqConsumer implements RocketMQListener<MessageExt> {

    private final Map<String, MqMessageHandler> handlers = new HashMap<>();

    public BenefitMqConsumer(List<MqMessageHandler> handlerList) {
        for (MqMessageHandler handler : handlerList) {
            handlers.put(handler.tag(), handler);
        }
        log.info("处理器已注册 tag数={} tags={}", handlers.size(), handlers.keySet());
    }

    @Override
    public void onMessage(MessageExt message) {
        long start = System.currentTimeMillis();
        String tag = message.getTags();
        String body = new String(message.getBody(), StandardCharsets.UTF_8);

        // 恢复生产端的 traceId，让一条消息的生产与消费日志能串起来；
        // 消息头里没有（老消息或版本差异）时退而用 msgId，保证日志的 traceId 列不空
        String traceId = message.getUserProperty(TraceIdFilter.TRACE_HEADER);
        MDC.put(TraceIdFilter.TRACE_ID, StringUtils.hasText(traceId) ? traceId : message.getMsgId());
        try {
            log.info("收到消息 tag={} msgId={} body={}", tag, message.getMsgId(), LogUtil.briefBody(body));

            MqMessageHandler handler = handlers.get(tag);
            if (handler == null) {
                // 未知 tag 直接丢弃，不抛异常，否则会触发无意义的重投
                log.warn("无处理器，丢弃 tag={} msgId={}", tag, message.getMsgId());
                return;
            }
            try {
                handler.handle(body);
                log.info("处理完成 tag={} msgId={} 耗时={}ms", tag, message.getMsgId(), System.currentTimeMillis() - start);
            } catch (Exception e) {
                // 抛出后由 RocketMQ 按重试策略重投，这里必须先记日志保留现场
                log.error("消费失败 tag={} msgId={} retry={}", tag, message.getMsgId(), message.getReconsumeTimes(), e);
                throw e;
            }
        } finally {
            MDC.remove(TraceIdFilter.TRACE_ID);
        }
    }
}
