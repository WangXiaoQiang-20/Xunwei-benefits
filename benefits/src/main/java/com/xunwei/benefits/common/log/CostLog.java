package com.xunwei.benefits.common.log;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 方法耗时日志注解。
 * <p>
 * 标在 service 的对外方法上，切面会自动打印一行：
 * <pre>
 * [耗时] OrderService#createOrder 业务=下单 结果=成功 耗时=128ms
 * </pre>
 * 抛出异常时打 ERROR 并把异常信息带上，同时保留原始异常抛出，不影响业务。
 * <p>
 * 为什么不切成全量 service 包：正常路径每个方法都打一行会让日志里全是噪音，
 * 真正要看的业务节点反而被淹没。由开发者显式标注需要关注耗时的方法更清晰。
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface CostLog {

    /**
     * 业务名称，出现在日志的「业务=」字段，例如「下单」「发货」「核销回调」。
     */
    String value();

    /**
     * 是否打印入参。默认关闭：service 入参里通常含手机号、账号等个人信息，
     * 需要看参数时请在方法体内的业务日志里脱敏输出，不要开这个开关。
     */
    boolean args() default false;

    /**
     * 慢方法阈值（毫秒）。超过该值即使成功也打 WARN，便于发现性能退化。
     */
    long slowThreshold() default 500;
}
