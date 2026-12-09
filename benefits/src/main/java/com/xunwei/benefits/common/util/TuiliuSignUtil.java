package com.xunwei.benefits.common.util;

import cn.hutool.crypto.digest.DigestUtil;

/**
 * @Description: 推流签名工具类(MD5)
 * @Date: Created in 2026-07-03
 */
public class TuiliuSignUtil {

    /**
     * 计算签名: MD5(bodyJSON + appSecret)
     *
     * @param bodyJson  请求体JSON字符串
     * @param appSecret 应用密钥
     * @return 32位小写MD5签名
     */
    public static String calculateSign(String bodyJson, String appSecret) {
        String rawString = bodyJson + appSecret;
        return DigestUtil.md5Hex(rawString).toLowerCase();
    }

    /**
     * 验证签名
     *
     * @param bodyJson  请求体JSON字符串
     * @param appSecret 应用密钥
     * @param sign      待验证的签名
     * @return 是否验证通过
     */
    public static boolean verifySign(String bodyJson, String appSecret, String sign) {
        if (bodyJson == null || appSecret == null || sign == null) {
            return false;
        }
        String calculatedSign = calculateSign(bodyJson, appSecret);
        return calculatedSign.equalsIgnoreCase(sign);
    }
}
