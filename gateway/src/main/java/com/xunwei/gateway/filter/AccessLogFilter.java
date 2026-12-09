package com.xunwei.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * 入口日志与链路 ID。
 * <p>
 * 统一在这里生成 traceId 并透传给下游，好处是排查问题时一个 ID 能串起网关和服务的日志。
 */
@Component
@Slf4j
public class AccessLogFilter implements GlobalFilter, Ordered {

    private static final String TRACE_HEADER = "X-Trace-Id";
    private static final String START_ATTR = "requestStartTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String traceId = request.getHeaders().getFirst(TRACE_HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }

        String finalTraceId = traceId;
        ServerHttpRequest mutated = request.mutate()
                .header(TRACE_HEADER, finalTraceId)
                .build();

        exchange.getAttributes().put(START_ATTR, System.currentTimeMillis());

        return chain.filter(exchange.mutate().request(mutated).build())
                .doFinally(signal -> {
                    Long start = exchange.getAttribute(START_ATTR);
                    long cost = start == null ? 0 : System.currentTimeMillis() - start;
                    log.info("请求完成 path={} status={} cost={}ms",
                            request.getURI().getPath(), exchange.getResponse().getStatusCode(), cost);
                });
    }

    @Override
    public int getOrder() {
        return -200;
    }
}
