package com.xunwei.benefits.common.log;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * traceId 过滤器。
 * <p>
 * 网关会在请求头 X-Trace-Id 里带 traceId，这里取出来塞进 MDC，
 * logback 的 pattern 里用 %X{traceId} 输出，这样一次请求打出来的每条日志
 * 都带同一个 ID，排查时 grep 一个 ID 就能串起整条链路。
 * <p>
 * 直连服务（不经网关）时没有这个头，本地生成一个，保证日志格式不缺字段。
 * <p>
 * 必须在最外层执行，否则 Controller 之前的日志拿不到 traceId。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    public static final String TRACE_ID = "traceId";
    public static final String TRACE_HEADER = "X-Trace-Id";

    /** MDC 里的用户标识，预留：网关透传后可用于日志按用户归集 */
    public static final String USER_KEY = "userId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String traceId = request.getHeader(TRACE_HEADER);
        if (!StringUtils.hasText(traceId)) {
            traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
        MDC.put(TRACE_ID, traceId);
        response.setHeader(TRACE_HEADER, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            // 线程池复用，必须清理，否则下一个请求会串上上一个的 traceId
            MDC.remove(TRACE_ID);
            MDC.remove(USER_KEY);
        }
    }
}
