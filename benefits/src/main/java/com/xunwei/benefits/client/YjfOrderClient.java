package com.xunwei.benefits.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 易积分订单系统（yjf-order）出站客户端。
 * <p>
 * 两个关键改动：
 * 1. 用 url 指定固定地址，不再依赖注册中心，少一个必须启动的中间件；
 * 2. 返回值用 String 接收，由调用方解析，避免 Feign 的 Jackson 与 fastjson2 的 JSONObject
 *    相互转换时踩坑（JSONObject 是 Map 子类，反序列化行为容易因版本不同而变化）。
 */
@FeignClient(name = "yjf-order", url = "${benefits.feign.yjf-order-url}", path = "yjforder")
public interface YjfOrderClient {

    /** 渠道信息，body 直接传 appId 字符串 */
    @RequestMapping(value = "channel/getChannelByAppId", method = RequestMethod.POST)
    String channelInfo(@RequestBody String appId);

    /** 渠道商品基础信息 */
    @RequestMapping(value = "basesku/info", method = RequestMethod.POST)
    String channelBaseSkuInfo(@RequestParam("itemId") String itemId,
                              @RequestParam("channelId") Long channelId);

    /** 渠道商品（带省份） */
    @RequestMapping(value = "channelsku/provinceChannelSkuInfo", method = RequestMethod.POST)
    String provinceChannelSkuInfo(@RequestBody String param);

    /** 按易积分 SKU 查渠道商品 */
    @RequestMapping(value = "channelsku/provinceChannelSkuInfoByYJFSku", method = RequestMethod.POST)
    String provinceChannelSkuInfoByYJFSku(@RequestBody String param);

    /** 渠道商品对应的易积分 SKU 列表（发货用） */
    @RequestMapping(value = "yjfsku/getChannelYjfSku", method = RequestMethod.POST)
    String channelYjfSku(@RequestParam("channelId") Long channelSkuId);

    /** 发送短信 */
    @RequestMapping(value = "system/sendSms", method = RequestMethod.POST)
    String sendSms(@RequestBody String param);

    /** 下单 */
    @RequestMapping(value = "orderApi", method = RequestMethod.POST)
    String orderApi(@RequestParam("appId") String appId,
                    @RequestParam("outTradeNo") String outTradeNo,
                    @RequestParam("channelOrderNo") String channelOrderNo,
                    @RequestParam("outTradeDate") String outTradeDate,
                    @RequestParam("mobile") String mobile,
                    @RequestParam("channelProductSn") String channelProductSn,
                    @RequestParam("amount") Integer amount,
                    @RequestParam("areaId") String areaId,
                    @RequestParam("sign") String sign);
}
