package com.douyin.controller;

import com.douyin.common.result.Result;
import com.douyin.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/common")
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigService sysConfigService;

    @GetMapping("/config")
    public Result<Map<String, String>> getAllConfigs() {
        log.info("获取全局配置");
        Map<String, String> configs = sysConfigService.getAllConfigs();
        return Result.success(configs);
    }

    @GetMapping("/config/{key}")
    public Result<String> getConfig(@PathVariable String key) {
        log.info("获取配置: {}", key);
        String value = sysConfigService.getConfigValue(key);
        return Result.success(value);
    }

    @PostMapping("/config/refresh")
    public Result<String> refreshConfig() {
        log.info("刷新配置缓存");
        sysConfigService.refreshCache();
        return Result.success("配置缓存已刷新");
    }

    @PostMapping("/config/update")
    public Result<String> updateConfig(@RequestParam String key, @RequestParam String value) {
        log.info("更新配置: {} = {}", key, value);
        sysConfigService.updateConfig(key, value);
        return Result.success("配置更新成功");
    }

    @PostMapping("/config/batch")
    public Result<String> batchUpdateConfig(@RequestBody Map<String, String> configs) {
        log.info("批量更新配置: {} 项", configs.size());
        sysConfigService.batchUpdateConfigs(configs);
        return Result.success("批量更新成功");
    }
}
