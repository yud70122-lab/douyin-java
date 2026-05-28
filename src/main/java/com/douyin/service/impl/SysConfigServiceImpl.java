package com.douyin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.douyin.common.bloom.RedisBloomFilter;
import com.douyin.common.utils.CacheHelper;
import com.douyin.entity.SysConfig;
import com.douyin.mapper.SysConfigMapper;
import com.douyin.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysConfigServiceImpl extends ServiceImpl<SysConfigMapper, SysConfig> implements SysConfigService {

    private static final String CACHE_KEY = "sys:config:all";
    private static final String SINGLE_KEY_PREFIX = "sys:config:";

    private final CacheHelper cacheHelper;
    private final RedisBloomFilter configBloomFilter;

    private final Map<String, String> localCache = new ConcurrentHashMap<>();

    @Override
    public Map<String, String> getAllConfigs() {
        Map<String, String> cached = cacheHelper.get(CACHE_KEY);
        if (cached != null) {
            return cached;
        }

        List<SysConfig> configs = list();
        Map<String, String> configMap = new ConcurrentHashMap<>();
        for (SysConfig config : configs) {
            configMap.put(config.getKey(), config.getValue());
            configBloomFilter.add(config.getKey());
        }

        cacheHelper.set(CACHE_KEY, configMap, 30, TimeUnit.MINUTES);
        localCache.putAll(configMap);
        return configMap;
    }

    @Override
    public String getConfigValue(String key) {
        return getConfigValue(key, null);
    }

    @Override
    public String getConfigValue(String key, String defaultValue) {
        if (key == null || key.isEmpty()) {
            return defaultValue;
        }

        if (!configBloomFilter.contains(key)) {
            return defaultValue;
        }

        String singleKey = SINGLE_KEY_PREFIX + key;
        String value = cacheHelper.get(singleKey);
        if (value != null) {
            return "NULL".equals(value) ? defaultValue : value;
        }

        SysConfig config = getOne(new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getKey, key));
        if (config != null) {
            cacheHelper.set(singleKey, config.getValue(), 30, TimeUnit.MINUTES);
            localCache.put(key, config.getValue());
            return config.getValue();
        } else {
            cacheHelper.set(singleKey, "NULL", 5, TimeUnit.MINUTES);
            return defaultValue;
        }
    }

    @Override
    public void refreshCache() {
        cacheHelper.delete(CACHE_KEY);
        List<SysConfig> configs = list();
        for (SysConfig config : configs) {
            String singleKey = SINGLE_KEY_PREFIX + config.getKey();
            cacheHelper.delete(singleKey);
        }
        localCache.clear();
        log.info("SysConfig cache refreshed");
    }

    @Override
    public void updateConfig(String key, String value) {
        SysConfig config = getOne(new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getKey, key));
        if (config != null) {
            config.setValue(value);
            config.setUpdateTime(new Date());
            updateById(config);
        } else {
            config = new SysConfig();
            config.setKey(key);
            config.setValue(value);
            save(config);
        }

        String singleKey = SINGLE_KEY_PREFIX + key;
        cacheHelper.set(singleKey, value, 30, TimeUnit.MINUTES);
        cacheHelper.delete(CACHE_KEY);
        localCache.put(key, value);
        configBloomFilter.add(key);
    }

    @Override
    public void batchUpdateConfigs(Map<String, String> configs) {
        for (Map.Entry<String, String> entry : configs.entrySet()) {
            updateConfig(entry.getKey(), entry.getValue());
        }
    }
}
