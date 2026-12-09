package com.xunwei.benefits.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 访问日志拦截器。
 * <p>
 * 只记录路径和耗时，不打印请求体，避免手机号、券码这类敏感信息落日志。
 * traceId 由 {@link com.xunwei.benefits.common.log.TraceIdFilter} 放进 MDC，
 * 由 logback pattern 统一输出，这里不再重复拼接。
 */
@Slf4j
@Component
public class AccessLogInterceptor implements HandlerInterceptor {

    private static final String START_ATTR = "_req_start";

    /**
     * 慢请求阈值。接口级别（含网关耗时）比方法内部阈值放得宽，
     * 走到这里还超 3 秒说明整条链路真的慢了，值得单独告警。
     */
    private static final long SLOW_THRESHOLD_MS = 3000;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_ATTR, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        Object start = request.getAttribute(START_ATTR);
        long cost = start == null ? 0 : System.currentTimeMillis() - (Long) start;
        // 超过阈值的请求单独 WARN，便于快速捞出慢接口
        if (cost >= SLOW_THRESHOLD_MS) {
            log.warn("慢请求 path={} status={} cost={}ms", request.getRequestURI(), response.getStatus(), cost);
        } else {
            log.info("请求完成 path={} status={} cost={}ms", request.getRequestURI(), response.getStatus(), cost);
        }
    }
}
