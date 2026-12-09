package com.xunwei.benefits.common.mq;

/**
 * 消息处理器。
 * <p>
 * 消费端和本地降级执行共用同一个接口，保证「有 MQ」和「没 MQ」两种情况下业务逻辑只有一份。
 */
public interface MqMessageHandler {

    /**
     * 该处理器负责的 tag，与 MqConstants 中的常量对应。
     */
    String tag();

    /**
     * 处理消息。
     *
     * @param payload JSON 字符串
     */
    void handle(String payload);
}
