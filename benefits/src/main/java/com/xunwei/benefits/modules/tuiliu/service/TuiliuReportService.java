package com.xunwei.benefits.modules.tuiliu.service;

import com.xunwei.benefits.common.dto.TuiliuReportRequest;
import com.xunwei.common.result.tuiliu.TuiliuReportResponse;
import com.xunwei.common.result.tuiliu.TuiliuErrorCodeEnum;
import com.xunwei.benefits.common.log.CostLog;
import com.xunwei.benefits.modules.tuiliu.entity.TuiliuChannel;
import com.xunwei.benefits.modules.tuiliu.entity.TuiliuReport;
import com.xunwei.benefits.modules.tuiliu.mapper.TuiliuReportMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 推流获客上报服务。
 * <p>
 * 校验顺序刻意保持不变：参数 → 批次内查重 → 库内查重 → 落库。
 * 这个顺序决定了对方拿到的错误码，改动会直接影响对接方的重试逻辑。
 * <p>
 * 日志规范：对外打调用方维度（appId/channelId），对内打批次索引。
 * 手机号属于个人信息，只允许脱敏输出。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TuiliuReportService {

    private final TuiliuReportMapper reportMapper;

    private static final int MAX_BATCH_SIZE = 100;

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    /**
     * 批量接收推流上报。
     */
    @CostLog(value = "推流上报", slowThreshold = 1000)
    @Transactional(rollbackFor = Exception.class)
    public TuiliuReportResponse orderCallback(List<TuiliuReportRequest> requests, TuiliuChannel channel) {
        String appId = channel.getAppId();
        Long channelId = channel.getId();
        log.info("上报开始 appId={} channel={} 条数={}", appId, channelId, requests == null ? 0 : requests.size());

        if (requests == null || requests.isEmpty()) {
            log.warn("上报批次为空 appId={}", appId);
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.PARAM_INVALID);
        }
        if (requests.size() > MAX_BATCH_SIZE) {
            log.warn("上报超上限 appId={} 条数={} 上限={}", appId, requests.size(), MAX_BATCH_SIZE);
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.PARAM_INVALID);
        }

        List<TuiliuReport> toSave = new ArrayList<>(requests.size());
        Set<String> batchKeys = new HashSet<>();
        Set<String> flowIds = new HashSet<>();
        Set<String> phones = new HashSet<>();

        for (int i = 0; i < requests.size(); i++) {
            TuiliuReportRequest request = requests.get(i);
            TuiliuReportResponse invalid = validate(request);
            if (invalid != null) {
                log.warn("上报校验失败 appId={} index={} 原因={}", appId, i, invalid.getMessage());
                return invalid;
            }

            String key = request.getFlowId() + "_" + request.getPhone();
            if (!batchKeys.add(key)) {
                log.warn("上报批次重复 appId={} index={} flowId={}", appId, i, request.getFlowId());
                return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.DUPLICATE_REPORT);
            }
            flowIds.add(request.getFlowId());
            phones.add(request.getPhone());

            TuiliuReport report = new TuiliuReport();
            report.setChannelId(channelId);
            report.setSku(request.getSku());
            report.setFlowId(request.getFlowId());
            report.setPhone(request.getPhone());
            report.setPushTime(parsePushTime(request.getPushTime()));
            toSave.add(report);
        }

        Set<String> existing = reportMapper.selectExistingKeys(channelId, flowIds, phones)
                .stream()
                .map(r -> r.getFlowId() + "_" + r.getPhone())
                .collect(Collectors.toSet());
        if (existing.stream().anyMatch(batchKeys::contains)) {
            // 只打条数，不打具体 key，避免手机号进日志
            log.warn("上报库内重复 appId={} 命中数={}", appId, existing.size());
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.DUPLICATE_REPORT);
        }

        Date now = new Date();
        try {
            for (TuiliuReport report : toSave) {
                report.setReceiveTime(now);
                report.setCallbackStatus(0);
                report.setCallbackRetryCount(0);
                report.setIsDelete(0);
                report.setCreateTime(now);
                report.setUpdateTime(now);
                reportMapper.insert(report);
            }
            log.info("上报完成 appId={} channel={} 条数={}", appId, channelId, toSave.size());
            return TuiliuReportResponse.success();
        } catch (DuplicateKeyException e) {
            // 并发上报时唯一键兜底，属于可预期情况，不算系统错误
            log.warn("上报唯一键冲突 appId={} 条数={}", appId, toSave.size());
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.DUPLICATE_REPORT);
        } catch (Exception e) {
            log.error("上报落库异常 appId={} 条数={}", appId, toSave.size(), e);
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.SYSTEM_ERROR);
        }
    }

    private TuiliuReportResponse validate(TuiliuReportRequest request) {
        if (request == null) {
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.PARAM_INVALID);
        }
        if (!StringUtils.hasText(request.getFlowId())) {
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.PARAM_INVALID, "flowId不能为空");
        }
        if (!StringUtils.hasText(request.getSku())) {
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.PARAM_INVALID, "sku不能为空");
        }
        if (!StringUtils.hasText(request.getPhone()) || !PHONE_PATTERN.matcher(request.getPhone()).matches()) {
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.PHONE_FORMAT_ERROR);
        }
        if (!StringUtils.hasText(request.getPushTime())) {
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.PARAM_INVALID, "推送时间不能为空");
        }
        return null;
    }

    private Date parsePushTime(String text) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(text);
        } catch (ParseException e) {
            log.error("推送时间格式错误 text={}", text);
            return null;
        }
    }
}
