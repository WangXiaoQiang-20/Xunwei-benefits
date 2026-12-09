package com.xunwei.benefits.common.util;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * 安全校验工具类
 * 用于所有接口的安全校验
 */
@Slf4j
public class SecurityUtil {
    
    /**
     * API密钥
     */
    private static final String API_SECRET_KEY = "YJF_API_SECRET_2025";
    
    /**
     * 手机号解密密钥
     */
    private static final String MOBILE_DECRYPT_KEY = "YJF_MOBILE_KEY";
    
    /**
     * HMAC算法
     */
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    
    /**
     * 请求有效期（毫秒）
     */
    private static final long REQUEST_VALIDITY_PERIOD = 5 * 60 * 1000; // 5分钟
    
    /**
     * 获取手机号解密密钥
     * @return 解密密钥
     */
    public static String getMobileDecryptKey() {
        return MOBILE_DECRYPT_KEY;
    }
    
    /**
     * 验证请求的合法性
     * @param params 所有请求参数
     * @param signature 签名
     * @return 是否验证通过
     */
    public static boolean validateRequest(Map<String, String> params, String signature) {
        // 从参数中提取必需的安全参数
        String timestamp = params.get("timestamp");
        String nonce = params.get("nonce");
        
        if (timestamp == null || nonce == null || signature == null) {
            return false;
        }
        
        // 验证时间戳有效性
        if (!validateTimestamp(timestamp)) {
            return false;
        }
        
        // 计算签名并验证
        String calculatedSignature = calculateSignature(params);
        return signature.equals(calculatedSignature);
    }

    
    /**
     * 验证请求的合法性（通用方法，支持任意参数）
     * @param signature 签名
     * @param params 业务参数
     * @param timestamp 时间戳
     * @param nonce 随机数
     * @return 是否验证通过
     */
    public static boolean validateRequest(String signature, String timestamp, String nonce, Map<String, String> params) {
        // 验证时间戳有效性
        if (!validateTimestamp(timestamp)) {
            return false;
        }
        
        // 构造包含安全参数的完整参数Map用于签名计算
        Map<String, String> fullParams = new HashMap<>();
        if (params != null) {
            fullParams.putAll(params);
        }
        fullParams.put("timestamp", timestamp);
        fullParams.put("nonce", nonce);
        
        // 计算签名并验证
        String calculatedSignature = calculateSignature(fullParams);
        return signature.equals(calculatedSignature);
    }
    
    /**
     * 验证时间戳有效性（防止重放攻击）
     * @param timestampStr 时间戳字符串
     * @return 是否在有效期内
     */
    public static boolean validateTimestamp(String timestampStr) {
        try {
            long timestamp = Long.parseLong(timestampStr);
            long currentTimestamp = System.currentTimeMillis();
            return Math.abs(currentTimestamp - timestamp) <= REQUEST_VALIDITY_PERIOD;
        } catch (NumberFormatException e) {
            log.warn("时间戳格式错误 timestamp={}", timestampStr);
            return false;
        }
    }
    
    /**
     * 计算请求签名（通用方法）
     * @param params 所有请求参数（会自动排除signature参数）
     * @return 签名值
     */
    public static String calculateSignature(Map<String, String> params) {
        // 使用TreeMap保证参数按key排序，确保签名一致性
        Map<String, String> sortedParams = new TreeMap<>(params);
        
        // 构造签名原文，排除signature参数本身
        StringBuilder rawSignatureBuilder = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            // 排除签名参数本身
            if (!"signature".equals(entry.getKey()) && entry.getValue() != null) {
                rawSignatureBuilder.append(entry.getKey()).append(entry.getValue());
            }
        }
        rawSignatureBuilder.append(API_SECRET_KEY);
        
        String rawSignature = rawSignatureBuilder.toString();
        return calculateHMAC(rawSignature);
    }
    
    /**
     * 计算请求签名（指定参数方式）
     * @param params 用于签名的参数
     * @return 签名值
     */
    public static String calculateSignature(String... params) {
        // 构造签名原文
        StringBuilder rawSignatureBuilder = new StringBuilder();
        for (String param : params) {
            if (param != null) {
                rawSignatureBuilder.append(param);
            }
        }
        rawSignatureBuilder.append(API_SECRET_KEY);
        
        String rawSignature = rawSignatureBuilder.toString();
        return calculateHMAC(rawSignature);
    }
    
    /**
     * 构造安全的请求参数（通用方法）
     * @param businessParams 业务参数
     * @return 包含所有必要安全参数的Map
     */
    public static Map<String, String> buildSecureRequestParams(Map<String, String> businessParams) {
        Map<String, String> params = new HashMap<>();
        
        // 添加业务参数
        if (businessParams != null) {
            params.putAll(businessParams);
        }
        
        // 添加安全参数
        long timestamp = System.currentTimeMillis();
        params.put("timestamp", String.valueOf(timestamp));
        
        // 生成随机数
        String nonce = generateNonce(16);
        params.put("nonce", nonce);
        
        // 计算签名
        String signature = calculateSignature(params);
        params.put("signature", signature);
        
        return params;
    }
    
    /**
     * 计算HMAC-SHA256签名
     * @param data 需要签名的数据
     * @return 签名值
     */
    private static String calculateHMAC(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec secretKeySpec = new SecretKeySpec(API_SECRET_KEY.getBytes("UTF-8"), HMAC_ALGORITHM);
            mac.init(secretKeySpec);
            byte[] result = mac.doFinal(data.getBytes("UTF-8"));
            return bytesToHex(result);
        } catch (Exception e) {
            log.error("HMAC计算失败", e);
            throw new RuntimeException("签名计算失败", e);
        }
    }
    
    /**
     * 生成随机字符串
     * @param length 长度
     * @return 随机字符串
     */
    public static String generateNonce(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            int index = (int) (Math.random() * chars.length());
            sb.append(chars.charAt(index));
        }
        return sb.toString();
    }
    
    /**
     * 将字节数组转换为十六进制字符串
     * @param bytes 字节数组
     * @return 十六进制字符串
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString().toLowerCase();
    }
}