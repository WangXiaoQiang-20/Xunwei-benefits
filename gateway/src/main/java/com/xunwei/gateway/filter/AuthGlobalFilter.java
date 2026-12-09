package com.xunwei.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xunwei.common.result.ApiResponse;
import com.xunwei.common.result.ResultCodeEnum;
import com.xunwei.gateway.config.WhiteListConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 鉴权过滤器。
 * <p>
 * 只做「有没有带来凭证」这一层，真正的业务验签（渠道 RSA 签名、阿里回调签名、推流 X-Sign）
 * 依赖数据库里的 appSecret，必须放在 benefits 服务内完成，网关不参与。
 * <p>
 * 开发期可以把 gateway.auth.enabled 设为 false 直接跳过。
 */
@Component
@Slf4j
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final String TOKEN_HEADER = "X-Auth-Token";

    private final WhiteListConfig whiteList;
    private final ObjectMapper objectMapper;

    @Value("${gateway.auth.enabled:false}")
    private boolean authEnabled;

    @Value("${gateway.auth.token:}")
    private String expectedToken;

    public AuthGlobalFilter(WhiteListConfig whiteList, ObjectMapper objectMapper) {
        this.whiteList = whiteList;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (!authEnabled || whiteList.isWhite(path)) {
            return chain.filter(exchange);
        }

        String token = request.getHeaders().getFirst(TOKEN_HEADER);
        if (!StringUtils.hasText(token)) {
            log.warn("缺少凭证 path={}", path);
            return reject(exchange, "缺少鉴权凭证");
        }
        if (StringUtils.hasText(expectedToken) && !expectedToken.equals(token)) {
            log.warn("凭证无效 path={}", path);
            return reject(exchange, "鉴权凭证无效");
        }
        return chain.filter(exchange);
    }

    /**
     * 鉴权失败：HTTP 状态保留 401 供前端拦截器跳登录，报文体用统一码表表达业务语义。
     */
    private Mono<Void> reject(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body;
        try {
            body = objectMapper.writeValueAsBytes(ApiResponse.fail(ResultCodeEnum.UNAUTHORIZED, message));
        } catch (JsonProcessingException e) {
            log.error("鉴权响应序列化失败 code={}", ResultCodeEnum.UNAUTHORIZED.getCode(), e);
            return Mono.error(e);
        }
        DataBuffer buffer = response.bufferFactory().wrap(body);
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
