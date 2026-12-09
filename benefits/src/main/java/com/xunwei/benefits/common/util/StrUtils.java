package com.xunwei.benefits.common.util;

import java.text.DecimalFormat;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
* @Description:    工具类
* @Author:         feng
* @CreateDate:     2025/6/9 13:35
* @Version:        1.0
*/
public class StrUtils {
    /**
     * 异常格式化
     */
    public static String exceptionFormat(Exception e){
        StringBuffer sb = new StringBuffer();
        if (e != null) {
            for (StackTraceElement element : e.getStackTrace()) {
                sb.append("\r\n\t").append(element);
            }
        }
        return sb.toString();
    }

    public static String moileMark(String mobile){
        StringBuilder maskedNumber = new StringBuilder();
        maskedNumber.append(mobile.substring(0, 3));
        maskedNumber.append("****");
        maskedNumber.append(mobile.substring(7));

        return maskedNumber.toString();
    }

    /**
     * 随机数
     */
    public static String create_nonce_str(int length) {
        StringBuffer buffer = new StringBuffer("0123456789");
        StringBuffer sb = new StringBuffer();
        Random random = new Random();
        int range = buffer.length();
        for (int i = 0; i < length; i ++) {
            sb.append(buffer.charAt(random.nextInt(range)));
        }
        return sb.toString();
    }

    /**
     * 18位订单号
     */
    public static String orderCode() {
        String date = DateUtils.getNowYYYYMMDD();
        String yy = date.substring(2,4);
        String mm = date.substring(4,6);
        String dd = date.substring(6,8);
        String currentTime = String.valueOf(System.currentTimeMillis()/1000);
        currentTime = currentTime.substring(1,currentTime.length());
        String str = String.valueOf(Integer.parseInt(yy)+Integer.parseInt(mm)+Integer.parseInt(dd));
        String flag = str.substring(str.length()-2,str.length());
        //识别码 + 验证码 + 时间戳 + 随机码
        String code = "91"+flag+currentTime+StrUtils.create_nonce_str(5);
        return code;
    }

    /**
     * 18位识别码
     */
    public static String orderCode(String identify) {
        String date = DateUtils.getNowYYYYMMDD();
        String yy = date.substring(2,4);
        String mm = date.substring(4,6);
        String dd = date.substring(6,8);
        String currentTime = String.valueOf(System.currentTimeMillis()/1000);
        currentTime = currentTime.substring(1,currentTime.length());
        String str = String.valueOf(Integer.parseInt(yy)+Integer.parseInt(mm)+Integer.parseInt(dd));
        String flag = str.substring(str.length()-2,str.length());
        //识别码 + 验证码 + 时间戳 + 随机码
        String code = identify+flag+currentTime+StrUtils.create_nonce_str(5);
        return code;
    }

    /**
     * 格式化数字
     */
    public static String formatNumber(long number,int length){
        String formatStr = "";
        if(String.valueOf(number).length() >= length){
            return String.valueOf(number);
        }
        for(int i=0;i < length;i++){
            formatStr += "0";
        }
        DecimalFormat df = new DecimalFormat(formatStr);
        return df.format(number);
    }

    /**
     * 格式化时间戳
     */
    public static String formatTimestamp(Long timestamp){
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date(timestamp));
    }



    /**
     * 根据键值对填充字符串，如("hello ${name}",{name:"xiaoming"})
     */
    public static String renderString(String content, Map<String, String> map){
        Set<Map.Entry<String, String>> sets = map.entrySet();
        for(Map.Entry<String, String> entry : sets) {
            String regex = "\\{" + entry.getKey() + "\\}";
            Pattern pattern = Pattern.compile(regex);
            Matcher matcher = pattern.matcher(content);
            content = matcher.replaceAll(entry.getValue());
        }
        return content;
    }

    public static boolean isEmpty(String outTradeSn) {
        return outTradeSn == null || outTradeSn.isEmpty();
    }
}
