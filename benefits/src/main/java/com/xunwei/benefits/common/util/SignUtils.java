package com.xunwei.benefits.common.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.Formatter;
import java.util.Map;
import java.util.TreeMap;

public class SignUtils {
    public static String getSign(Map<String, Object> map, String secret) {
        String sysSign = null;
        try {
            TreeMap<String, Object> params = new TreeMap<>(map);
            StringBuilder sb = new StringBuilder("");
            for (Map.Entry entry : params.entrySet()) {
                String key = entry.getKey().toString();
                if (!key.equals("sign") && entry.getValue() != null) {
                    sb.append(entry.getKey()).append(entry.getValue());
                }
            }
            sysSign = sha256HMAC(sb.toString(), secret);
        } catch (Exception e) {
            System.out.println("Error Sign ===========" + e.getMessage());
        }
        return sysSign;
    }


    public static String sha256HMAC(String content, String secret) throws Exception{
        String hash = "";
        try {
            Mac sha256_HMAC = Mac.getInstance("HmacSHA256");
            SecretKeySpec secret_key = new SecretKeySpec(secret.getBytes("UTF-8"), "HmacSHA256");
            sha256_HMAC.init(secret_key);
            byte[] bytes = sha256_HMAC.doFinal(content.getBytes("UTF-8"));
            hash = byteToHex(bytes);
        } catch (Exception e) {
            System.out.println("Error HmacSHA256 ===========" + e.getMessage());
            throw e;
        }
        return hash;
    }

    private static String byteToHex(final byte[] hash) {
        Formatter formatter = new Formatter();
        for (byte b : hash) {
            formatter.format("%02x", b);
        }
        String result = formatter.toString();
        formatter.close();
        return result;
    }
}
