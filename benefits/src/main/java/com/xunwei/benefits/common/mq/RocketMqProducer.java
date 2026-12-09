package com.xunwei.benefits.common.mq;

import com.alibaba.fastjson2.JSON;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.benefits.common.log.TraceIdFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * RocketMQ 生产者，benefits.mq.enabled=true 时启用。
 * <p>
 * 用 ObjectProvider 取 RocketMQTemplate：如果只开了开关却没配 rocketmq.name-server，
 * 框架不会创建这个 bean，此时降级为「记录日志不发消息」而不是让整个服务启动失败。
 * 生产环境请务必把 rocketmq.name-server 配齐。
 * <p>
 * traceId 随消息头一起投递，消费端取出后放回 MDC，保证生产与消费的日志能串成一条链路。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "benefits.mq.enabled", havingValue = "true")
public class RocketMqProducer implements BenefitMqProducer {

    private final ObjectProvider<RocketMQTemplate> templateProvider;

    @Value("${benefits.mq.topic:benefit_topic}")
    private String topic;

    @Override
    public void send(String tag, Object payload) {
        doSend(tag, payload, null);
    }

    @Override
    public void sendDelay(String tag, Object payload, int delayLevel) {
        doSend(tag, payload, delayLevel);
    }

    private void doSend(String tag, Object payload, Integer delayLevel) {
        String destination = topic + ":" + tag;
        String body = payload instanceof String ? (String) payload : JSON.toJSONString(payload);

        RocketMQTemplate template = templateProvider.getIfAvailable();
        if (template == null) {
            log.error("MQ未就绪 dest={} body={}", destination, LogUtil.briefBody(body));
            return;
        }

        long start = System.currentTimeMillis();
        try {
            MessageBuilder<String> builder = MessageBuilder.withPayload(body);
            // traceId 走消息头，消费端据此恢复 MDC
            String traceId = MDC.get(TraceIdFilter.TRACE_ID);
            if (traceId != null) {
                builder.setHeader(TraceIdFilter.TRACE_HEADER, traceId);
            }
            Message<String> message = builder.build();

            SendResult result = delayLevel == null
                    ? template.syncSend(destination, message)
                    : template.syncSend(destination, message, 3000, delayLevel);
            log.info("发送成功 dest={} msgId={} cost={}ms",
                    destination, result.getMsgId(), System.currentTimeMillis() - start);
        } catch (Exception e) {
            // 发送失败不影响主流程，但日志要留全，方便按 body 补发
            log.error("发送失败 dest={} body={}", destination, LogUtil.briefBody(body), e);
        }
    }
}
