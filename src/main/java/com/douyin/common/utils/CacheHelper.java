package com.douyin.common.utils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class CacheHelper {

    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${spring.cache.redis.key-prefix:douyin:}")
    private String keyPrefix;

    @Value("${spring.cache.redis.default-expiration:1800}")
    private long defaultExpiration;

    private String buildKey(String key) {
        return keyPrefix + key;
    }

    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(buildKey(key), value, defaultExpiration, TimeUnit.SECONDS);
    }

    public void set(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(buildKey(key), value, timeout, unit);
    }

    public void setIfAbsent(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().setIfAbsent(buildKey(key), value, timeout, unit);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        Object value = redisTemplate.opsForValue().get(buildKey(key));
        return (T) value;
    }

    public <T> T getOrLoad(String key, long timeout, TimeUnit unit, java.util.function.Supplier<T> loader) {
        T cached = get(key);
        if (cached != null) {
            return cached;
        }
        T loaded = loader.get();
        if (loaded != null) {
            set(key, loaded, timeout, unit);
        } else {
            set(key, "NULL", timeout, unit);
        }
        return loaded;
    }

    public <T> T getOrLoadWithNullProtect(String key, long timeout, TimeUnit unit, java.util.function.Supplier<T> loader) {
        T cached = get(key);
        if (cached != null) {
            if ("NULL".equals(cached)) {
                return null;
            }
            return cached;
        }
        T loaded = loader.get();
        if (loaded == null) {
            set(key, "NULL", Math.min(timeout, 60), unit);
        } else {
            set(key, loaded, timeout, unit);
        }
        return loaded;
    }

    public Boolean delete(String key) {
        return redisTemplate.delete(buildKey(key));
    }

    public Long delete(Collection<String> keys) {
        return redisTemplate.delete(keys.stream().map(this::buildKey).toList());
    }

    public Boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(buildKey(key)));
    }

    public Boolean expire(String key, long timeout, TimeUnit unit) {
        return redisTemplate.expire(buildKey(key), timeout, unit);
    }

    public Long getExpire(String key) {
        return redisTemplate.getExpire(buildKey(key));
    }

    public Long increment(String key) {
        return redisTemplate.opsForValue().increment(buildKey(key));
    }

    public Long increment(String key, long delta) {
        return redisTemplate.opsForValue().increment(buildKey(key), delta);
    }

    public Long decrement(String key) {
        return redisTemplate.opsForValue().decrement(buildKey(key));
    }

    public Long decrement(String key, long delta) {
        return redisTemplate.opsForValue().decrement(buildKey(key), delta);
    }

    public void hSet(String key, String hashKey, Object value) {
        redisTemplate.opsForHash().put(buildKey(key), hashKey, value);
    }

    public void hSetAll(String key, Map<String, Object> map) {
        redisTemplate.opsForHash().putAll(buildKey(key), map);
    }

    @SuppressWarnings("unchecked")
    public <T> T hGet(String key, String hashKey) {
        Object value = redisTemplate.opsForHash().get(buildKey(key), hashKey);
        return (T) value;
    }

    public Map<Object, Object> hGetAll(String key) {
        return redisTemplate.opsForHash().entries(buildKey(key));
    }

    public Long hDelete(String key, Object... hashKeys) {
        return redisTemplate.opsForHash().delete(buildKey(key), hashKeys);
    }

    public Boolean hHasKey(String key, String hashKey) {
        return redisTemplate.opsForHash().hasKey(buildKey(key), hashKey);
    }

    public Long hSize(String key) {
        return redisTemplate.opsForHash().size(buildKey(key));
    }

    public Boolean sAdd(String key, Object... values) {
        return redisTemplate.opsForSet().add(buildKey(key), values) > 0;
    }

    public Set<Object> sMembers(String key) {
        return redisTemplate.opsForSet().members(buildKey(key));
    }

    public Boolean sIsMember(String key, Object value) {
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(buildKey(key), value));
    }

    public Long sRemove(String key, Object... values) {
        return redisTemplate.opsForSet().remove(buildKey(key), values);
    }

    public Long sSize(String key) {
        return redisTemplate.opsForSet().size(buildKey(key));
    }

    public Boolean lPush(String key, Object value) {
        return redisTemplate.opsForList().leftPush(buildKey(key), value) > 0;
    }

    public Boolean rPush(String key, Object value) {
        return redisTemplate.opsForList().rightPush(buildKey(key), value) > 0;
    }

    @SuppressWarnings("unchecked")
    public <T> T lPop(String key) {
        Object value = redisTemplate.opsForList().leftPop(buildKey(key));
        return (T) value;
    }

    @SuppressWarnings("unchecked")
    public <T> T rPop(String key) {
        Object value = redisTemplate.opsForList().rightPop(buildKey(key));
        return (T) value;
    }

    public List<Object> lRange(String key, long start, long end) {
        return redisTemplate.opsForList().range(buildKey(key), start, end);
    }

    public Long lSize(String key) {
        return redisTemplate.opsForList().size(buildKey(key));
    }

    public Set<String> keys(String pattern) {
        return redisTemplate.keys(keyPrefix + pattern + "*");
    }

    public void cleanByPattern(String pattern) {
        Set<String> keys = keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}
