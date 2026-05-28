package com.douyin.common.bloom;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

@Configuration
@RequiredArgsConstructor
public class BloomFilterConfig {

    private final RedisTemplate<String, Object> redisTemplate;

    @Bean
    public RedisBloomFilter configBloomFilter() {
        return new RedisBloomFilter(redisTemplate, "bloom:sys_config", 1000, 0.01);
    }
}
