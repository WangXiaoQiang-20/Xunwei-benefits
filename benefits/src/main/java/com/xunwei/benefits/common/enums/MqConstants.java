package com.xunwei.benefits.common.enums;

/**
 * MQ Topic 与 Tag 常量。
 * <p>
 * Tag 按业务用途区分，消费端按 tag 过滤，避免所有回调挤在一个队列里互相阻塞。
 */
public final class MqConstants {

    private MqConstants() {
    }

    /** 权益业务统一 Topic */
    public static final String TOPIC_BENEFIT = "benefit_topic";

    /** 阿里权益核销回调 */
    public static final String TAG_ALI_BENEFIT_CALLBACK = "ali_benefit_callback";

    /** 电信（CTCC）行销回调，原 CtccCallbackEvent 的替代 */
    public static final String TAG_CTCC_CALLBACK = "ctcc_callback";

    /** 河南移动回调 */
    public static final String TAG_CMCC_HENAN_CALLBACK = "cmcc_henan_callback";

    /** 河北移动充值回调 */
    public static final String TAG_CMCC_HEBEI_RECHARGE_CALLBACK = "cmcc_hebei_recharge_callback";

    /** 河北移动核销回调 */
    public static final String TAG_CMCC_HEBEI_VERIFY_CALLBACK = "cmcc_hebei_verify_callback";

    /** 生产者组 */
    public static final String PRODUCER_GROUP = "benefit-producer-group";

    /** 消费者组 */
    public static final String CONSUMER_GROUP = "benefit-consumer-group";
}
