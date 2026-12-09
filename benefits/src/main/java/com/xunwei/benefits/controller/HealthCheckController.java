package com.xunwei.benefits.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查。
 * <p>
 * 说明：路径用 /health，不再占用 /actuator/health。
 * 旧服务是自己写了 /actuator/health 覆盖框架端点，容易和 actuator 的内置端点冲突；
 * 新服务里 /actuator/health 交给框架提供，返回结构与原来一致（{"status":"UP"}），
 * 网关把 /entitlement/actuator/** 转发过来即可，监控不需要改配置。
 */
@RestController
public class HealthCheckController {

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "UP");
        return result;
    }
}
