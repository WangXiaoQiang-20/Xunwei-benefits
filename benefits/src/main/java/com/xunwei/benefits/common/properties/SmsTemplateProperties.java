package com.xunwei.benefits.common.properties;

import com.xunwei.benefits.common.enums.SmsTemplateEnum;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "sms-template")
public class SmsTemplateProperties {

    private Map<String, SignatureConfig> signature = new HashMap<>();

    /**
     * 根据签名名称获取签名配置
     * 上游自行判断签名是否存在
     * @param sc 签名名称
     * @return 签名配置
     */
    public SignatureConfig getSignatureConfig(String sc) {
        return signature.get(sc);
    }

    @Data
    public static class SignatureConfig {
        private String name;
        private Map<String, Integer> codes = new HashMap<>();

        public Integer code(SmsTemplateEnum t) {
            Integer code = codes.get(t.getKey());
            if (code == null) throw new IllegalStateException("签名 [" + name + "] 未配置: " + t);
            return code;
        }
    }
}