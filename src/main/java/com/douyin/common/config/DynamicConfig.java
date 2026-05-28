package com.douyin.common.config;

import com.douyin.service.SysConfigService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicConfig {

    private final SysConfigService sysConfigService;

    @Getter
    private volatile boolean rateLimitEnabled = true;

    @Getter
    private volatile boolean sqlPerformanceMonitorEnabled = true;

    @Getter
    private volatile boolean logEnabled = true;

    @Getter
    private volatile String env = "prod";

    private static final String RATE_LIMIT_KEY = "system.rate.limit.enabled";
    private static final String SQL_PERF_KEY = "system.sql.performance.monitor";
    private static final String LOG_ENABLED_KEY = "system.log.enabled";
    private static final String ENV_KEY = "system.env";

    @Scheduled(fixedDelay = 60000, initialDelay = 10000)
    public void refreshDynamicConfig() {
        try {
            String rateLimit = sysConfigService.getConfigValue(RATE_LIMIT_KEY, "true");
            rateLimitEnabled = Boolean.parseBoolean(rateLimit);

            String sqlPerf = sysConfigService.getConfigValue(SQL_PERF_KEY, "true");
            sqlPerformanceMonitorEnabled = Boolean.parseBoolean(sqlPerf);

            String logSwitch = sysConfigService.getConfigValue(LOG_ENABLED_KEY, "true");
            logEnabled = Boolean.parseBoolean(logSwitch);

            String envVal = sysConfigService.getConfigValue(ENV_KEY, "prod");
            env = envVal;

            log.debug("动态配置刷新: rateLimit={}, sqlPerf={}, log={}, env={}",
                    rateLimitEnabled, sqlPerformanceMonitorEnabled, logEnabled, env);
        } catch (Exception e) {
            log.warn("动态配置刷新失败，使用默认值", e);
        }
    }
}
