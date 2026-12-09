package com.xunwei.benefits.common.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.concurrent.ThreadLocalRandom;

/**
* @Description:    日期格式化工具
* @Author:         feng
* @CreateDate:     2020/3/9 14:02
* @Version:        1.0
*/
public class DateUtils {

    /**
     * 判定否在两时间内
     * @author      feng
     * @return
     * @exception
     * @date        2020/3/7 19:06
     */
    public static boolean complareTime(String beginTimeStr,String endTimeStr,String reviewTime){
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-ddH:mm:ss");
        try {
            Long beginTime = df.parse(beginTimeStr).getTime();
            Long endTime = df.parse(endTimeStr).getTime();
            Long time = df.parse(reviewTime).getTime();
            if(beginTime <= time && endTime >= time){
                return true;
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * 判定否在两时间内
     * @author      feng
     * @return
     * @exception
     * @date        2020/3/7 19:06
     */
    public static boolean complareTime(String timeStr,String reviewTime){
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-ddH:mm:ss");
        try {
            Long time = df.parse(timeStr).getTime();
            Long complareTime = df.parse(reviewTime).getTime();
            if(complareTime < time){
                return true;
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static boolean complareDate(String firstDate,String secondDate){
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        try {
            Long firstDateTime = df.parse(firstDate).getTime();
            Long secondDateTime = df.parse(secondDate).getTime();
            if(firstDateTime >= secondDateTime){
                return true;
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * 格式化时间戳
     */
    public static String formatTimestamp(Long timestamp){
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date(timestamp));
    }

    public static final Calendar getNowCalendar() {
        Calendar mydate = GregorianCalendar.getInstance();
        mydate.setFirstDayOfWeek(2);
        mydate.setMinimalDaysInFirstWeek(7);
        return mydate;
    }

    private static final String formatCalendar(Calendar mydate, String pattern) {
        SimpleDateFormat format = new SimpleDateFormat(pattern);
        return format.format(mydate.getTime());
    }

    public static final Calendar getCalendarFromYYYYMMDD(String dateStr) {
        Calendar mydate = getNowCalendar();
        mydate.set(Integer.parseInt(dateStr.substring(0, 4)),
                Integer.parseInt(dateStr.substring(5, 7)) - 1,
                Integer.parseInt(dateStr.substring(8, 10)));

        return mydate;
    }

    public static final Calendar getCalendarFromYYYYMMDDHHmmss2(String dateStr) {
        Calendar mydate = getNowCalendar();
        mydate.set(Integer.parseInt(dateStr.substring(0, 4)),
                Integer.parseInt(dateStr.substring(5, 7)) - 1,
                Integer.parseInt(dateStr.substring(8, 10)),
                Integer.parseInt(dateStr.substring(11, 13)),
                Integer.parseInt(dateStr.substring(14, 16)),
                Integer.parseInt(dateStr.substring(17, 19)));
        return mydate;
    }

    public static final String format2YYYY_MM_DD(Calendar mydate) {
        return formatCalendar(mydate, "yyyy-MM-dd");
    }

    public static final String format2YYYY_MM(Calendar mydate) {
        return formatCalendar(mydate, "yyyy-MM");
    }

    public static final String format2YYYYMM(Calendar mydate) {
        return formatCalendar(mydate, "yyyyMM");
    }

    public static final String format2YYYYMMDD(Calendar mydate) {
        return formatCalendar(mydate, "yyyyMMdd");
    }

    public static final String format2YYYYMMDD2(Calendar mydate) {
        return formatCalendar(mydate, "yyyy/MM/dd");
    }

    public static final String format2YYYYMMDD_CHS(Calendar mydate) {
        return formatCalendar(mydate, "yyyy年MM月dd日");
    }

    public static final String format2YYYYMMDDHHmmss1(Calendar mydate) {
        return formatCalendar(mydate, "yyyy-MM-dd HH:mm:ss");
    }

    public static final String format2YYYYMMDDHHmmss1(Date date) {
        return formatCalendar(formatCalender(date), "yyyy-MM-dd HH:mm:ss");
    }

    public static final String format2YYYYMMDDHHmmss2(Calendar mydate) {
        return formatCalendar(mydate, "yyyyMMddHHmmss");
    }

    public static final String format2YYYYMMDDHHmmss2(Date mydate) {
        return formatCalendar(formatCalender(mydate), "yyyyMMddHHmmss");
    }

    /**
     * 给 Date 随机增加 1~10 秒
     * @param originalDate 原始时间
     * @return 偏移后的新 Date 对象（原对象不变，线程安全）
     */
    public static Date addRandomSeconds(Date originalDate) {
        // 1. Date -> Instant (精确到纳秒)
        Instant instant = originalDate.toInstant();

        // 2. 生成 1~10 秒的随机偏移量
        int secondsToAdd = ThreadLocalRandom.current().nextInt(1, 11); // 1~10  inclusive

        // 3. 偏移并转回 Date
        return Date.from(instant.plusSeconds(secondsToAdd));
    }

    public static final String format2YYYYMMDDHHmmsssss(Calendar mydate) {
        return formatCalendar(mydate, "yyyyMMddHHmmssSSS");
    }

    public static final Date formatMonth(String month){
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM");
        Date date = null;
        try {
            date = simpleDateFormat.parse(month);
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return date;
    }

    public static final Date formatDate(String mydate){
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM");
        Date date = null;
        try {
            date = simpleDateFormat.parse(mydate);
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return date;
    }

    public static final Calendar formatCalender(Date date){
        Calendar mydate = getNowCalendar();
        mydate.setTime(date);
        return mydate;
    }

    public static final String getNowYYYY_MM_DD() {
        Calendar mydate = getNowCalendar();
        return format2YYYY_MM_DD(mydate);
    }

    public static final String getNowYYYYMMDD() {
        Calendar mydate = getNowCalendar();
        return format2YYYYMMDD(mydate);
    }

    public static final String getNowYYYYMM() {
        Calendar mydate = getNowCalendar();
        return format2YYYYMM(mydate);
    }

    public static final String getNowYYYY_MM() {
        Calendar mydate = getNowCalendar();
        return format2YYYY_MM(mydate);
    }

    public static final String getNowYYYYMMDDHHmmss1() {
        Calendar mydate = getNowCalendar();
        return format2YYYYMMDDHHmmss1(mydate);
    }

    public static final String getNowYYYYMMDDHHmmss2() {
        Calendar mydate = getNowCalendar();
        return format2YYYYMMDDHHmmss2(mydate);
    }

    public static final String getNowYYYYMMDDHHmmsssss() {
        Calendar mydate = getNowCalendar();
        return format2YYYYMMDDHHmmsssss(mydate);
    }

    /**
     * 获取当月第一天，最后一天
     */
    public static final String getMonthDay(Date date) {
        // 获取当月第一天和最后一天
        Calendar cale = null;
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        String firstday, lastday;
        // 获取前月的第一天
        cale = Calendar.getInstance();
        cale.setTime(date);
        cale.add(Calendar.MONTH, 0);
        cale.set(Calendar.DAY_OF_MONTH, 1);
        firstday = format.format(cale.getTime());
        // 获取前月的最后一天
        cale.setTime(date);
        cale.add(Calendar.MONTH, 1);
        cale.set(Calendar.DAY_OF_MONTH, 0);
        lastday = format.format(cale.getTime());
        return firstday + "," + lastday;
    }


    /**
     * 日期天数+ -
     */
    public static final Calendar calendarReckon_DAY(int amount) {
        Calendar myCalendar = getNowCalendar();
        myCalendar.add(Calendar.DATE, amount);
        return myCalendar;
    }

    /**
     * 月份+ -
     */
    public static final Calendar calendarReckon_MONTH(int amount) {
        Calendar myCalendar = getNowCalendar();
        myCalendar.add(Calendar.MONTH, amount);
        return myCalendar;
    }

    /**
　　 *字符串的日期格式的计算
　　 */
    public static int daysBetween(String smdate,String bdate){
        try {
            SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd");
            Calendar cal = Calendar.getInstance();
            cal.setTime(sdf.parse(smdate));
            long time1 = cal.getTimeInMillis();
            cal.setTime(sdf.parse(bdate));
            long time2 = cal.getTimeInMillis();
            long between_days=(time2-time1)/(1000*3600*24);
            return Integer.parseInt(String.valueOf(between_days));
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return 0;
    }
    /**
     * LocalDateTime 转 String yyyy-MM-dd HH:mm:ss
     */
    public static String formatLocalDateTime(LocalDateTime localDateTime) {
        return localDateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 根据 RocketMQ 延迟等级，返回「当前时间 + 对应延迟」后的时间
     *
     * @param delayLevel RocketMQ 延迟等级(1~18)
     * @return 延迟后的 Date；等级非法时返回当前时间
     */
    public static Date nowPlusDelayLevel(int delayLevel) {
        if (delayLevel < 1 || delayLevel >= DELAY_LEVEL_SECONDS.length) {
            return new Date();
        }
        return Date.from(Instant.now().plusSeconds(DELAY_LEVEL_SECONDS[delayLevel]));
    }

    /**
     * RocketMQ 延迟等级对应的延迟秒数
     * 等级: 1=1s 2=5s 3=10s 4=30s 5=1m 6=2m 7=3m 8=4m 9=5m 10=6m 11=7m
     *       12=8m 13=9m 14=10m 15=20m 16=30m 17=1h 18=2h
     */
    private static final long[] DELAY_LEVEL_SECONDS = {
            0L, 1L, 5L, 10L, 30L, 60L, 120L, 180L, 240L, 300L,
            360L, 420L, 480L, 540L, 600L, 1200L, 1800L, 3600L, 7200L
    };

}
