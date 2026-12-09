package com.xunwei.benefits.modules.order.service;

import cn.hutool.http.HttpRequest;
import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.common.log.CostLog;
import com.xunwei.benefits.common.log.LogUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 短链服务。
 * <p>
 * 短信里要放领取链接，长链容易被运营商截断，所以统一转短链。
 * 转换失败不影响短信发送，直接把原链接塞回去，不能因为短链服务挂了就发不出短信。
 */
@Slf4j
@Service
public class ShortLinkService {

    @Value("${shortLink.server.convert:}")
    private String convertUrl;

    /**
     * 把长链接转成短链后缀。
     *
     * @return 短链后缀（如 abc123）；失败时返回 null，调用方自行降级
     */
    @CostLog(value = "短链转换", slowThreshold = 2000)
    public String convert(String name, String url) {
        if (!StringUtils.hasText(convertUrl)) {
            log.debug("短链未配置，降级长链");
            return null;
        }
        log.info("短链转换开始 url={}", LogUtil.brief(url, 200));
        try {
            Map<String, String> params = new LinkedHashMap<>();
            if (name != null) {
                params.put("name", name.substring(0, Math.min(200, name.length())));
            }
            params.put("url", url);

            StringBuilder form = new StringBuilder();
            for (Map.Entry<String, String> entry : params.entrySet()) {
                if (form.length() > 0) {
                    form.append('&');
                }
                form.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
                        .append('=')
                        .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }

            String body = HttpRequest.post(convertUrl)
                    .body(form.toString())
                    .contentType("application/x-www-form-urlencoded;charset=UTF-8")
                    .timeout(5000)
                    .execute()
                    .body();

            JSONObject response = JSONObject.parseObject(body);
            String data = response == null ? null : response.getString("data");
            String shortCode = data == null ? null : data.replaceAll(".*/(.*)", "$1");
            log.info("短链转换完成 code={}", shortCode);
            return shortCode;
        } catch (Exception e) {
            // 短链失败不能阻断短信，记录后返回 null 让调用方降级
            log.error("短链转换失败 url={}", LogUtil.brief(url, 200), e);
            return null;
        }
    }
}
