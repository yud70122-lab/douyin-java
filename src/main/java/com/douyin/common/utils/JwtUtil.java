package com.douyin.common.utils;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class JwtUtil {

    @Value("${jwt.secret:douyin-secret-key-2024}")
    private String secret;

    @Value("${jwt.expire:86400}")
    private long expireSeconds;

    public String generateToken(Long userId, String phone) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("phone", phone);
        claims.put("jti", IdUtil.fastSimpleUUID());
        claims.put("iat", System.currentTimeMillis());
        claims.put("exp", System.currentTimeMillis() + expireSeconds * 1000);

        String header = Base64.getUrlEncoder().encodeToString(
                "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = Base64.getUrlEncoder().encodeToString(
                JSON.toJSONString(claims).getBytes(StandardCharsets.UTF_8));
        String signature = sign(header + "." + payload);

        return header + "." + payload + "." + signature;
    }

    public Map<String, Object> parseToken(String token) {
        if (StrUtil.isBlank(token)) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        String header = parts[0];
        String payload = parts[1];
        String signature = parts[2];

        String expectedSignature = sign(header + "." + payload);
        if (!expectedSignature.equals(signature)) {
            log.warn("JWT签名验证失败");
            return null;
        }

        String payloadJson = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
        Map<String, Object> claims = JSON.parseObject(payloadJson, Map.class);

        Long exp = claims.get("exp") != null ? ((Number) claims.get("exp")).longValue() : null;
        if (exp != null && exp < System.currentTimeMillis()) {
            log.warn("JWT已过期");
            return null;
        }

        return claims;
    }

    public Long getUserId(String token) {
        Map<String, Object> claims = parseToken(token);
        if (claims == null) {
            return null;
        }
        Object userId = claims.get("userId");
        return userId != null ? ((Number) userId).longValue() : null;
    }

    public boolean validateToken(String token) {
        return parseToken(token) != null;
    }

    private String sign(String data) {
        return cn.hutool.crypto.digest.HMacUtil.hmacSha256Hex(data, secret);
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }
}
