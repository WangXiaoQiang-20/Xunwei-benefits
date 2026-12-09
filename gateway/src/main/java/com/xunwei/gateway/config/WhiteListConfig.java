package com.xunwei.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 免鉴权白名单。
 * <p>
 * 渠道回调、健康检查这类由第三方直接调用的接口，不能要求带 token。
 */
@Data
@Component
@ConfigurationProperties(prefix = "gateway.white-list")
public class WhiteListConfig {

    /**
     * 免鉴权路径，支持 Ant 风格。
     */
    private List<String> paths = new ArrayList<>();

    /**
     * 判断路径是否在白名单内。
     */
    public boolean isWhite(String path) {
        if (path == null || paths.isEmpty()) {
            return false;
        }
        for (String pattern : paths) {
            if (match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    private boolean match(String pattern, String path) {
        if ("/**".equals(pattern)) {
            return true;
        }
        if (pattern.endsWith("/**")) {
            String prefix = pattern.substring(0, pattern.length() - 3);
            return path.startsWith(prefix);
        }
        return pattern.equals(path);
    }
}
