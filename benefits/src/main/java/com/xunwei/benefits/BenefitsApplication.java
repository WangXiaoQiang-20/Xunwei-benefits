package com.xunwei.benefits;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 权益业务服务启动类。
 * <p>
 * 说明：本服务不接注册中心。出站 Feign 用固定 URL（见 application.yml 的 benefits.feign 配置），
 * 等第二个业务服务出现时再引入 Nacos，改动只涉及依赖和一行配置。
 */
@SpringBootApplication
@MapperScan({
        "com.xunwei.benefits.modules.order.mapper",
        "com.xunwei.benefits.modules.channel.mapper",
        "com.xunwei.benefits.modules.product.mapper",
        "com.xunwei.benefits.modules.benefit.mapper",
        "com.xunwei.benefits.modules.tuiliu.mapper"
})
@EnableFeignClients(basePackages = "com.xunwei.benefits.client")
@EnableTransactionManagement
@EnableAsync
public class BenefitsApplication {

    public static void main(String[] args) {
        SpringApplication.run(BenefitsApplication.class, args);
    }
}
