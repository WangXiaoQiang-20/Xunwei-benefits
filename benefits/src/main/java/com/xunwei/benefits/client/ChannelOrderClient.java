package com.xunwei.benefits.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * 渠道订单系统（channel-order）出站客户端，用于把核销结果回传各运营商。
 */
@FeignClient(name = "channel-order", url = "${benefits.feign.channel-order-url}", path = "channel")
public interface ChannelOrderClient {

    /** 电信行权回调 */
    @RequestMapping(value = "/ctcc/exercise/report", method = RequestMethod.POST)
    String reportExerciseResult(@RequestBody String request);

    /** 河南中移互核销回传 */
    @RequestMapping(value = "/cmcc-henan/commonEquityCleared", method = RequestMethod.POST)
    String commonBenefitCleared(@RequestBody String request);

    /** 河南权益状态变更通知 */
    @RequestMapping(value = "/henan-equity/notifications/status", method = RequestMethod.POST)
    String notificationsStatus(@RequestBody String request);

    /** 河北移动核销回传 */
    @RequestMapping(value = "/cmcc-hb/notifications/status", method = RequestMethod.POST)
    String hebeiClearedNotification(@RequestBody String request);
}
