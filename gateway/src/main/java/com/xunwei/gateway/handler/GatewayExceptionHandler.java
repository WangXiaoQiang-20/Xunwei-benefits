package com.xunwei.gateway.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xunwei.common.result.ApiResponse;
import com.xunwei.common.result.ResultCodeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 网关统一异常响应。
 * <p>
 * 下游连不上、超时、路由不存在时，返回和业务服务一致的 JSON 结构，
 * 前端不用为网关错误单独写一套解析。
 */
@Component
@Order(-1)
@Slf4j
@RequiredArgsConstructor
public class GatewayExceptionHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ex);
        }
        String path = exchange.getRequest().getURI().getPath();
        log.error("网关异常 path={}", path, ex);

        // 部分连接异常没有 message，退化用异常类名，避免前端拿到空白提示
        String detail = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        byte[] body;
        try {
            body = objectMapper.writeValueAsBytes(
                    ApiResponse.fail(ResultCodeEnum.SYS_ERROR, "网关异常: " + detail));
        } catch (JsonProcessingException e) {
            log.error("网关异常响应序列化失败 path={}", path, e);
            return Mono.error(ex);
        }
        response.setStatusCode(HttpStatus.OK);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        DataBuffer buffer = response.bufferFactory().wrap(body);
        return response.writeWith(Mono.just(buffer));
    }
}
