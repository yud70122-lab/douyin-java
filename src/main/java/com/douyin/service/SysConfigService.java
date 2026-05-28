package com.douyin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.douyin.entity.SysConfig;

import java.util.List;
import java.util.Map;

public interface SysConfigService extends IService<SysConfig> {

    Map<String, String> getAllConfigs();

    String getConfigValue(String key);

    String getConfigValue(String key, String defaultValue);

    void refreshCache();

    void updateConfig(String key, String value);

    void batchUpdateConfigs(Map<String, String> configs);
}
