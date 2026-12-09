package com.xunwei.benefits.common.log;

import org.slf4j.MDC;
import org.springframework.util.StringUtils;

/**
 * 日志脱敏与格式化工具。
 * <p>
 * 手机号、券码、账号属于个人信息，一律不允许明文落日志。
 * 所有 service 打印这类字段时统一走这里，不要各写各的 substring。
 * <p>
 * 脱敏规则：
 * <ul>
 *   <li>手机号 13812345678 → 138****5678</li>
 *   <li>账号/昵称 保留首尾各 1 位，中间用 * 填充</li>
 *   <li>券码 保留前 4 位，其余用 * 填充</li>
 *   <li>订单号不脱敏，它是排查主键，脱敏后无法追踪</li>
 * </ul>
 */
public final class LogUtil {

    private LogUtil() {
    }

    /**
     * 当前线程的 traceId，用于需要在消息体里显式带上的场景（如 MQ 消费、异步线程）。
     */
    public static String traceId() {
        String traceId = MDC.get(TraceIdFilter.TRACE_ID);
        return traceId == null ? "-" : traceId;
    }

    /**
     * 手机号脱敏：13812345678 → 138****5678。
     */
    public static String maskMobile(String mobile) {
        if (!StringUtils.hasText(mobile)) {
            return "";
        }
        if (mobile.length() < 7) {
            return "***";
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    /**
     * 账号脱敏：保留首尾各 1 位，中间统一 3 个 *。
     * 长度小于 3 时整体打码，避免暴露全部内容。
     */
    public static String maskAccount(String account) {
        if (!StringUtils.hasText(account)) {
            return "";
        }
        if (account.length() < 3) {
            return "***";
        }
        return account.charAt(0) + "***" + account.charAt(account.length() - 1);
    }

    /**
     * 券码脱敏：保留前 4 位。券码一旦泄露可以被直接核销，属于高危字段。
     */
    public static String maskCoupon(String coupon) {
        if (!StringUtils.hasText(coupon)) {
            return "";
        }
        if (coupon.length() <= 4) {
            return "****";
        }
        return coupon.substring(0, 4) + "****";
    }

    /**
     * 任意字符串截断，防止超长报文把日志撑爆。
     * 下游接口的原始响应体动辄几 KB，直接打会让日志文件迅速膨胀。
     */
    public static String brief(String text, int maxLength) {
        if (text == null) {
            return "null";
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...(len=" + text.length() + ")";
    }

    /**
     * 下游响应体截断，默认 500 字符，够看出 return_code 和错误信息。
     */
    public static String briefBody(String body) {
        return brief(body, 500);
    }
}
