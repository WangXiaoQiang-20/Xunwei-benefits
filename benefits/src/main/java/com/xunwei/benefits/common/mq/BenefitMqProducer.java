package com.xunwei.benefits.common.mq;

/**
 * 消息生产者。
 * <p>
 * 抽象成接口的目的：业务代码不关心消息最终走 RocketMQ 还是本地线程池。
 * 本地开发通常没有 MQ 环境，如果强依赖 MQ，服务起不来会直接卡住整个重构进度。
 */
public interface BenefitMqProducer {

    /**
     * 发送消息。
     *
     * @param tag     业务标签，见 MqConstants
     * @param payload 消息体，会被序列化成 JSON
     */
    void send(String tag, Object payload);

    /**
     * 延迟发送。
     *
     * @param delayLevel RocketMQ 延迟等级 1-18
     */
    void sendDelay(String tag, Object payload, int delayLevel);
}
