package com.xunwei.benefits.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * 渠道订单系统（channel-order）出站客户端，用于把已发放的券码回传给电信。
 */
@FeignClient(name = "channel-order", url = "${benefits.feign.channel-order-url}", path = "channel")
public interface ChannelOrderClient {

    /** 电信行权回调 */
    @RequestMapping(value = "/ctcc/exercise/report", method = RequestMethod.POST)
    String reportExerciseResult(@RequestBody String request);
}
