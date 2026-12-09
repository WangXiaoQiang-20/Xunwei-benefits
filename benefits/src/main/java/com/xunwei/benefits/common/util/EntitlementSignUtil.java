package com.xunwei.benefits.common.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class EntitlementSignUtil {

    public static final String HMAC_SHA256_ALGORITHM = "HmacSHA256";
    public static final String SIGN_PARAM = "sign";

    /**
     * 内部服务通信共享密钥
     */
    private static final String SECRET_KEY = "internal_service_secret_key";

    /**
     * 生成HMAC签名（默认UTF-8编码）
     *
     * @param params 请求参数Map
     * @return 签名字符串
     */
    public static String generateSignature(Map<String, String> params) {
        return generateSignature(params, "UTF-8");
    }

    /**
     * 生成HMAC签名
     *
     * @param params     请求参数Map
     * @param charset    字符集编码
     * @return 签名字符串
     */
    public static String generateSignature(Map<String, String> params, String charset) {
        try {
            // 获取待签名字符串
            String content = getSignContent(params);

            // 使用HMAC-SHA256算法生成签名
            Mac mac = Mac.getInstance(HMAC_SHA256_ALGORITHM);
            SecretKeySpec secretKeySpec = new SecretKeySpec(SECRET_KEY.getBytes(charset), HMAC_SHA256_ALGORITHM);
            mac.init(secretKeySpec);
            byte[] rawHmac = mac.doFinal(content.getBytes(charset));

            // 将签名转换为十六进制字符串
            StringBuilder hexString = new StringBuilder();
            for (byte b : rawHmac) {
                String hex = Integer.toHexString(0xFF & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("生成签名失败", e);
        }
    }

    /**
     * 验证签名（默认UTF-8编码）
     *
     * @param params 请求参数Map
     * @return 验证结果 true-验证通过，false-验证失败
     */
    public static boolean verifySignature(Map<String, String> params) {
        return verifySignature(params, "UTF-8");
    }

    /**
     * 验证签名
     *
     * @param params     请求参数Map
     * @param charset    字符集编码
     * @return 验证结果 true-验证通过，false-验证失败
     */
    public static boolean verifySignature(Map<String, String> params, String charset) {
        if (!params.containsKey(SIGN_PARAM)) {
            return false;
        }

        String sign = params.get(SIGN_PARAM);
        // 生成待签名字符串（不包含sign参数）
        String content = getSignContent(params);

        // 生成签名并比较
        String generatedSign = generateSignature(params, charset);

        return generatedSign.equals(sign);
    }

    /**
     * 按照参数名ASCII码从小到大排序（字典序）
     * 签名sign参数不参与生成签名
     *
     * @param params 请求参数
     * @return 拼接后的待签名字符串
     */
    public static String getSignContent(Map<String, String> params) {
        StringBuffer content = new StringBuffer();
        List<String> keys = new ArrayList<String>(params.keySet());
        Collections.sort(keys);
        int index = 0;
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            String value = params.get(key);

            // sign参数不参与签名
            if (!SIGN_PARAM.equalsIgnoreCase(key)) {
                if (key != null && value != null && !key.isEmpty() && !value.isEmpty()) {
                    content.append((index == 0 ? "" : "&") + key + "=" + value);
                    index++;
                }
            }
        }
        return content.toString();
    }
}
