package com.douyin.common.aspect;

import cn.hutool.core.util.StrUtil;
import com.douyin.common.annotation.RateLimiter;
import com.douyin.common.exception.RateLimitException;
import com.douyin.common.utils.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> limitScript;

    @Value("${rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${rate-limit.default-limit:100}")
    private int defaultLimit;

    @Value("${rate-limit.default-time-window:60000}")
    private long defaultTimeWindow;

    @Around("@annotation(com.douyin.common.annotation.RateLimiter)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        if (!enabled) {
            return point.proceed();
        }

        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        RateLimiter rateLimiter = method.getAnnotation(RateLimiter.class);

        int limit = rateLimiter.limit() > 0 ? rateLimiter.limit() : defaultLimit;
        long timeWindow = rateLimiter.timeWindow() > 0 ? rateLimiter.timeWindow() : defaultTimeWindow;
        TimeUnit timeUnit = rateLimiter.timeUnit();
        long windowMillis = timeUnit.toMillis(timeWindow);

        String key = buildKey(rateLimiter.key(), method);

        Long count = redisTemplate.execute(limitScript, Collections.singletonList(key), limit, windowMillis);

        if (count == null || count > limit) {
            log.warn("接口限流: key={}, limit={}, window={}ms", key, limit, windowMillis);
            throw new RateLimitException("请求过于频繁，请稍后再试");
        }

        return point.proceed();
    }

    private String buildKey(String annotationKey, Method method) {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder
                .getRequestAttributes()).getRequest();
        String ip = IpUtils.getIpAddr(request);
        String methodKey = StrUtil.isNotBlank(annotationKey) ? annotationKey
                : method.getDeclaringClass().getName() + "." + method.getName();
        return "rate_limit:" + ip + ":" + methodKey;
    }
}
