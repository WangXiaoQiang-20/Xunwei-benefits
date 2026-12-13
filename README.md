# xunwei-benefits

权益中台重构版：网关 + 业务服务两个进程，替代原有 `Entitlement` 四模块单体工程。

技术栈：Spring Boot 3.2.11 / Spring Cloud 2023.0.3 / JDK 21 / MyBatis-Plus 3.5.7 / fastjson2

## 目录结构

```
xunwei-benefits
├── pom.xml                 父 POM，只做版本管理
├── common/                 网关与业务服务共享的统一返回体
│   └── src/main/java/com/xunwei/common/result/
│       ├── ApiResponse     code/msg/data 三段式泛型返回体
│       ├── ResultCodeEnum  统一返回码（5 位字符串）
│       ├── tuiliu/         推流上报约定响应（Integer code + message，对外不可改）
│       └── ali/            阿里核销回调约定响应（String code + msg，对外不可改）
├── gateway/                网关 :8080，只做路由、鉴权、跨域
└── benefits/               业务服务 :8081
    └── src/main/java/com/xunwei/benefits/
        ├── common/         异常、枚举、DTO/VO、工具
        ├── config/         中间件装配
        ├── client/         出站 Feign（channel-order，电信行权回传）
        ├── common/mq/      消息通道（RocketMQ / 本地线程池双实现）
        └── modules/        按业务垂直切分
            ├── order/      订单：controller、service、mapper、entity、consumer
            ├── benefit/    阿里权益：账户查询、核销回调
            ├── channel/    渠道与渠道商品
            ├── product/    SKU 与发货明细查询
            └── tuiliu/     推流上报
```

## 启动

```bash
# 1. 配置数据源（用环境变量，不要把密码写进代码）
export DB_URL="jdbc:mysql://127.0.0.1:3306/entitlement?..."
export DB_USERNAME=root
export DB_PASSWORD=xxx

# 2. 编译
mvn clean package -DskipTests

# 3. 启动业务服务
java -jar benefits/target/benefits.jar

# 4. 启动网关
java -jar gateway/target/gateway.jar
```

访问入口统一走网关 `http://localhost:8080`，业务服务 `8081` 不建议直接对外。

## 接口清单

| 接口 | 方法 | 说明 |
|---|---|---|
| `/health` | GET | 健康检查（框架的 `/actuator/health` 同样可用） |
| `/order/orderApiWithProvince` | POST | 渠道下单（带省份） |
| `/order/createOrder` | POST | 权益后台创建订单 |
| `/order/createOrderOnlySms` | POST | 只发短信不发货 |
| `/order/resendOrder` | POST | 任务补发订单 |
| `/order/orderCancel` | POST | 订单撤销 |
| `/order/resendSms` | POST | 补发短信 |
| `/ali/order/account` | POST | 查淘票票/大麦账号（`accountType` 区分） |
| `/manage/queryAccount` | POST | 老后台接口，默认淘票票 |
| `/manage/queryDamaiAccount` | POST | 老后台接口，强制大麦 |
| `/ali/order/notify` | POST | 阿里核销回调 |
| `/notify/aliquanyi` | POST | 同上，保留旧路径兼容线上配置 |
| `/tuiliu/order/callback` | POST | 推流获客上报 |

## 网关路由

| 网关路径 | 转发到 | 说明 |
|---|---|---|
| `/entitlement/**` | 裁掉 `/entitlement` 后转发 | 兼容旧 context-path，第三方不需要改 URL |
| `/order/**`、`/notify/**`、`/tuiliu/**`、`/manage/**` | 原样转发 | 兼容旧路径 |
| `/api/**` | 裁掉 `/api` 后转发 | 新版本入口 |
| `/actuator/**` | 原样转发 | 监控探针 |

## 与旧工程的关键差异

1. **没有注册中心**。Feign 用固定 URL（`benefits.feign.*`），等第二个业务服务出现再接 Nacos，改一行配置即可。
2. **删除 daoservice 层**。旧工程 30 个 `XxxDaoService` 接口只是转发 mapper，现在 service 直接用 mapper + XML。
3. **所有自定义 SQL 在 XML**。位置 `benefits/src/main/resources/mapper/{模块}/`，方便后续加复杂查询。
4. **电信回调从进程内事件改成 MQ**。旧实现服务重启事件就丢，现在落 MQ 可重投。
5. **淘宝 SDK 需要本地安装一次**。`taobao-sdk-java-dingzhi` 不在中央仓库，首次拉代码要执行下面的命令，否则构建失败：

```bash
mvn install:install-file \
  -Dfile=E:/yjf/jar/taobao-sdk-java-dingzhi-110969-20250716.jar \
  -DgroupId=com.taobao \
  -DartifactId=taobao-sdk-java-dingzhi \
  -Dversion=110969-20250716 \
  -Dpackaging=jar
```
6. **短信账号密码移到配置**。旧代码里是类内明文常量。

## 日志规范

日志格式由 `logback-spring.xml` 统一控制，**代码里只写消息体，不拼时间、线程、traceId**。

### 行格式

```
2026-11-19 23:41:07.512 [http-nio-8081-exec-3] INFO  [a1b2c3d4e5f6] c.x.b.m.order.service.OrderService - [订单][下单] 开始 outTradeSn=SN001, channelId=10001
```

时间 · 线程 · 级别 · **traceId** · 类名 · 消息体。traceId 来自 `X-Trace-Id` 请求头（网关生成），无头时本地生成，写在 MDC 里，所以同一次请求的所有日志行都带同一个 ID。

### 消息体格式

```
[模块][动作] 字段=值, 字段=值 耗时=128ms
```

模块取值固定，新增模块先在 `logback-spring.xml` 头部登记：

| 模块 | 覆盖范围 |
|---|---|
| `[订单]` | 下单、补发、撤销、订单查询 |
| `[发货]` | 账号匹配、子订单展开、发码 |
| `[短信]` | 模板选择、短链、发送 |
| `[渠道]` | 渠道、渠道商品、发货 SKU 查询（本地库） |
| `[核销]` | 阿里权益核销回调 |
| `[推流]` | 推流上报 |
| `[MQ]` | 生产、消费、本地降级 |
| `[接口]` | Controller 层出入口 |
| `[异常]` | 全局异常 |
| `[耗时]` | 切面统一输出的方法耗时 |

### 级别约定

| 级别 | 用途 | 举例 |
|---|---|---|
| INFO | 关键流程进出、状态流转、下游调用结果 | 下单开始/完成、发码成功 |
| WARN | 业务拒绝、降级、可预期失败 | 渠道商品不存在、验签失败、慢请求 |
| ERROR | 异常、下游失败、数据不一致 | 发货异常、未匹配到子订单 |
| DEBUG | 循环内细粒度、完整下游报文 | 完整 body、子订单跳过原因 |

**判断标准**：这条日志出现时运维要不要被叫醒？要就是 ERROR，不需要但需要人后续看一眼是 WARN，纯记录是 INFO。

### 方法耗时

- service 对外方法标 `@CostLog("业务名")`，切面自动输出 `[耗时] OrderService#createOrder 业务=渠道下单 结果=成功 耗时=128ms`
- 超过阈值自动升级为 WARN：普通业务 500ms、下游调用 800~2000ms（在注解里配 `slowThreshold`）
- 切面切不到的私有核心方法（如 `issueCoupon`、`sendAllItems`），方法内手写 `long start` 并在出口打 `耗时=`
- Controller 层由 `AccessLogInterceptor` 统一记录，超过 3 秒打 `[接口][慢请求]`

### 脱敏（强制）

手机号、账号、券码**不允许明文进日志**，统一走 `LogUtil`：

| 方法 | 效果 | 用于 |
|---|---|---|
| `LogUtil.maskMobile` | 138****5678 | 手机号 |
| `LogUtil.maskAccount` | 首尾各留 1 位 | 淘宝/大麦账号、昵称 |
| `LogUtil.maskCoupon` | 保留前 4 位 | 券码、voucherId |
| `LogUtil.briefBody` | 截断 500 字符 | 下游响应体 |

订单号（`outTradeSn`、`subOutTradeSn`）不脱敏，它是排查主键，脱敏后无法追踪。请求体里含手机号时**不要整体 `toJSONString()` 打日志**，只打需要的字段。

### 输出文件

| 文件 | 内容 | 保留 |
|---|---|---|
| `logs/benefits.log` | 全量，异步写盘 | 30 天，单文件 500MB |
| `logs/benefits-error.log` | 仅 ERROR | 60 天，单文件 200MB |

排障顺序：先 grep `X-Trace-Id` 串起整条链路，再按模块过滤（如 `grep '\[发货\]'`）。

## 配置项

敏感配置全部走环境变量，默认值为空时会跳过对应调用而不是报错：

| 变量 | 用途 |
|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | 数据库 |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | Redis |
| `CHANNEL_ORDER_URL` | channel-order 地址（电信行权回传） |
| `MQ_ENABLED` | 是否启用 RocketMQ，默认 `false` |
| `SMS_USERNAME` / `SMS_PASSWORD` | 短信平台账号 |
| `ALI_APP_KEY` / `ALI_APP_SECRET` / `ALI_API_GATEWAY` | 阿里侧接口配置 |
| `INTERNAL_SECRET` | 内部服务验签密钥 |

## 待补齐

- 河南移动、河北移动回调：旧实现是独立异步 service，报文格式依赖对接方确认，本次只预留了 MQ tag，未迁移具体逻辑。`ChannelOrderClient` 里原先预留的 3 个回传方法因无调用点已删除，接入时按对接方报文补回。
- 旧工程未迁移的接口：`ActivityController`、`ShaanxiMobileController`、`ThirdPartyProductPoolController`、`TppWebController`、`OrderInfoController`、`TaskController`（定时任务按要求不做）。
