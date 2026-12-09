package com.xunwei.benefits.modules.tuiliu.service;

import com.xunwei.benefits.common.log.CostLog;
import com.xunwei.benefits.modules.tuiliu.entity.TuiliuChannel;
import com.xunwei.benefits.modules.tuiliu.mapper.TuiliuChannelMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 推流公司配置查询。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TuiliuChannelService {

    private final TuiliuChannelMapper channelMapper;

    /**
     * 按 appId 查启用的推流公司，查不到返回 null。
     */
    @CostLog("查询推流公司")
    public TuiliuChannel getByAppId(String appId) {
        if (appId == null || appId.isBlank()) {
            log.warn("appId为空");
            return null;
        }
        TuiliuChannel channel = channelMapper.selectByAppId(appId);
        if (channel == null) {
            log.warn("未找到推流公司 appId={}", appId);
            return null;
        }
        log.info("推流公司命中 appId={} channel={}", appId, channel.getId());
        return channel;
    }
}
