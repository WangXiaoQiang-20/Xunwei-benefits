package com.xunwei.benefits.common.util.ssl;

import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.Map;
import java.util.TreeMap;

/**
* @Description:    签名验签工具类
* @Author:         feng
* @CreateDate:     2019/9/11 19:06
* @Version:        1.0
*/
@Slf4j
public class SafeUtils {

    /**
    * 验证签名
    * @author      feng
    * @return
    * @exception
    * @date        2019/9/11 19:00
    */
    public static Boolean checkSign(Map<String, Object> signSourceMap, String publicKey) {

        try {
            String sign = MapUtils.getString(signSourceMap, "sign");
            if (StringUtils.isBlank(sign)) {
                log.warn("签名为空");
                return false;
            }
            String signStr = signSourceStr(signSourceMap);
            if (StringUtils.isBlank(publicKey)) {
                log.warn("未配置公钥");
                return false;
            }
            return SSLByAESUtils.verify(signStr, sign, publicKey, "UTF-8");
        } catch (Exception e) {
            log.error("验签异常", e);
        }
        return false;
    }

    /**
     * 验证签名
     * @author      feng
     * @return
     * @exception
     * @date        2019/9/11 19:00
     */
    public static Boolean checkSignJson(Map<String, Object> signSourceMap, String publicKey) {

        try {
            String sign = MapUtils.getString(signSourceMap, "sign");
            if (StringUtils.isBlank(sign)) {
                log.warn("签名为空");
                return false;
            }
            String signStr = signSourceJson(signSourceMap);
            if (StringUtils.isBlank(publicKey)) {
                log.warn("未配置公钥");
                return false;
            }
            return SSLByAESUtils.verify(signStr, sign, publicKey, "UTF-8");
        } catch (Exception e) {
            log.error("JSON验签异常", e);
        }
        return false;
    }

    /**
     * 签名
     * @author      feng
     * @return
     * @exception
     * @date        2019/9/11 19:05
     */
    public static String sign(Map<String, Object> signSourceMap, String privateKey) {
        try {
            String signStr = signSourceStr(signSourceMap);
            return SSLByAESUtils.sign(signStr, privateKey, "UTF-8");
        } catch (Exception e) {
            log.error("参数串签名异常", e);
        }
        return null;
    }

    /**
     * 签名
     * @author      feng
     * @return
     * @exception
     * @date        2019/9/11 19:05
     */
    public static String signStr(String content, String privateKey) {
        try {
            return SSLByAESUtils.sign(content, privateKey, "UTF-8");
        } catch (Exception e) {
            log.error("字符串签名异常", e);
        }
        return null;
    }

    /**
     * 签名
     * @author      feng
     * @return
     * @exception
     * @date        2019/9/11 19:05
     */
    public static String signJson(Map<String, Object> signSourceMap, String privateKey) {
        try {
            String signStr = signSourceJson(signSourceMap);
            return SSLByAESUtils.sign(signStr, privateKey, "UTF-8");
        } catch (Exception e) {
            log.error("JSON签名异常", e);
        }
        return null;
    }

    /**
    * 参数拼接转换
    * @author      feng
    * @return
    * @exception
    * @date        2019/9/11 19:01
    */
    public static String signSourceStr(Map<String, Object> signSourceMap) {
        Map<String, Object> treeMap = new TreeMap<>(signSourceMap);
        StringBuffer sb = new StringBuffer();
        for (String key : treeMap.keySet()) {
            if (StringUtils.isNotBlank(key) && !"sign".equals(key)) {
                String value = "";
                Object obj = treeMap.get(key);
                if (null != obj) {
                    value = String.valueOf(obj);
                }
                sb.append(key).append("=").append(value).append("&");
            }
        }
        String signStr = sb.toString();
        if (signStr.endsWith("&")) {
            signStr = signStr.substring(0, signStr.length() - 1);
        }
        return signStr;
    }

    public static String signSourceJson(Map<String, Object> signSourceMap) {
        Map<String, Object> treeMap = new TreeMap<>(signSourceMap);
        if(treeMap.containsKey("sign")){
            treeMap.remove("sign");
        }
        return JSONObject.toJSONString(treeMap);
    }


    /**
     * 参数拼接转换
     * @author      feng
     * @return
     * @exception
     * @date        2019/9/11 19:01
     */
    public static String signSourceStrNormal(Map<String, Object> signSourceMap) {
        Map<String, Object> treeMap = new TreeMap<>(signSourceMap);
        StringBuffer sb = new StringBuffer();
        for (String key : treeMap.keySet()) {
            if (StringUtils.isNotBlank(key) ) {
                String value = "";
                Object obj = treeMap.get(key);
                if (null != obj) {
                    value = String.valueOf(obj);
                }
                sb.append(key).append("=").append(value).append("&");
            }
        }
        String signStr = sb.toString();
        if (signStr.endsWith("&")) {
            signStr = signStr.substring(0, signStr.length() - 1);
        }
        return signStr;
    }
}
