package com.xunwei.benefits.common.mq;

import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.benefits.common.log.TraceIdFilter;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * 本地降级生产者，benefits.mq.enabled=false（默认）时生效。
 * <p>
 * 把消息直接丢给线程池执行对应的 MqMessageHandler，
 * 效果和「MQ + 消费者」一致，只是没有持久化和重试。
 * 这样本地开发不需要装 RocketMQ，代码路径却是同一条。
 * <p>
 * 线程池执行会丢 MDC，所以提交前先快照 traceId，执行时恢复，
 * 否则异步链路的日志会缺 traceId 列，排查时串不起来。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "benefits.mq.enabled", havingValue = "false", matchIfMissing = true)
public class LocalMqProducer implements BenefitMqProducer {

    private final Map<String, MqMessageHandler> handlers = new HashMap<>();
    private final Executor executor;

    public LocalMqProducer(List<MqMessageHandler> handlerList,
                           @Qualifier("threadPool") Executor executor) {
        for (MqMessageHandler handler : handlerList) {
            handlers.put(handler.tag(), handler);
        }
        this.executor = executor;
        log.info("本地MQ就绪 tags={}", handlers.keySet());
    }

    @Override
    public void send(String tag, Object payload) {
        submit(tag, payload, null);
    }

    @Override
    public void sendDelay(String tag, Object payload, int delayLevel) {
        // 本地模式不做真正的延迟，避免引入额外复杂度；需要延迟语义的场景请启用 MQ
        submit(tag, payload, delayLevel);
    }

    private void submit(String tag, Object payload, Integer delayLevel) {
        // 在调用线程里快照，线程池里的 MDC 是空的
        String traceId = MDC.get(TraceIdFilter.TRACE_ID);
        String body = payload instanceof String ? (String) payload : com.alibaba.fastjson2.JSON.toJSONString(payload);
        log.info("提交消息 tag={} body={}", tag, LogUtil.briefBody(body));

        executor.execute(() -> {
            if (traceId != null) {
                MDC.put(TraceIdFilter.TRACE_ID, traceId);
            }
            try {
                dispatch(tag, body);
            } finally {
                MDC.remove(TraceIdFilter.TRACE_ID);
            }
        });
    }

    private void dispatch(String tag, String body) {
        MqMessageHandler handler = handlers.get(tag);
        if (handler == null) {
            log.warn("无处理器 tag={}", tag);
            return;
        }
        long start = System.currentTimeMillis();
        try {
            handler.handle(body);
            log.info("处理完成 tag={} cost={}ms", tag, System.currentTimeMillis() - start);
        } catch (Exception e) {
            // 本地模式没有重试，失败只能靠日志人工补偿
            log.error("处理失败 tag={} body={}", tag, LogUtil.briefBody(body), e);
        }
    }
}
