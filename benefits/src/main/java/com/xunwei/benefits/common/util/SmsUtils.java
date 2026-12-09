package com.xunwei.benefits.common.util;

import cn.hutool.crypto.SecureUtil;
import cn.hutool.http.HttpRequest;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.common.log.LogUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 短信发送。
 * <p>
 * 相比旧实现的两点改动：
 * 1. 账号密码从配置文件读，不再硬编码在类里；
 * 2. 改成 Spring Bean 注入使用，不再每处 new 一个对象。
 * <p>
 * 模板映射表保持原样：运营商不同、模板 ID 不同，这套映射是跟短信平台约定死的，不能动。
 */
@Slf4j
@Component
public class SmsUtils {

    @Value("${sms.username:}")
    private String username;

    @Value("${sms.password:}")
    private String password;

    @Value("${sms.url:https://api-shss.zthysms.com/v2/sendSmsTp}")
    private String sendUrl;

    /**
     * 发送模板短信。
     */
    public void sendTemplateSms(Integer templateId, String signature, String mobile, JSONObject param) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            log.warn("短信账号未配置 mobile={} templateId={}", LogUtil.maskMobile(mobile), templateId);
            return;
        }
        long start = System.currentTimeMillis();
        long tKey = System.currentTimeMillis() / 1000;
        JSONObject request = new JSONObject();
        request.put("username", username);
        request.put("tKey", tKey);
        request.put("password", SecureUtil.md5(SecureUtil.md5(password) + tKey));
        request.put("tpId", templateId);
        request.put("signature", signature);
        request.put("ext", "");
        request.put("extend", "");

        JSONArray records = new JSONArray();
        JSONObject record = new JSONObject();
        record.put("mobile", mobile);
        record.put("tpContent", param);
        records.add(record);
        request.put("records", records);

        try {
            String result = HttpRequest.post(sendUrl)
                    .timeout(15000)
                    .contentType("application/json;charset=UTF-8")
                    .body(request.toJSONString())
                    .execute()
                    .body();
            log.info("短信平台返回 mobile={} 耗时={}ms 响应={}",
                    LogUtil.maskMobile(mobile), System.currentTimeMillis() - start, LogUtil.briefBody(result));
        } catch (Exception e) {
            log.error("短信发送异常 mobile={} templateId={} 耗时={}ms",
                    LogUtil.maskMobile(mobile), templateId, System.currentTimeMillis() - start, e);
        }
    }

    private String maskMobile(String mobile) {
        return LogUtil.maskMobile(mobile);
    }

}
