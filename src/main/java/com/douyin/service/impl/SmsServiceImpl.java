package com.douyin.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.douyin.common.exception.BusinessException;
import com.douyin.common.result.ResultCode;
import com.douyin.common.utils.CacheHelper;
import com.douyin.service.SmsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmsServiceImpl implements SmsService {

    private static final String SMS_CODE_KEY = "sms:code:";
    private static final String SMS_LIMIT_KEY = "sms:limit:";

    private final CacheHelper cacheHelper;

    @Override
    public void sendCode(String phone, String deviceId) {
        String limitKey = SMS_LIMIT_KEY + phone;
        Boolean canSend = cacheHelper.setIfAbsent(limitKey, "1", 60, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(canSend)) {
            throw new BusinessException(ResultCode.RATE_LIMIT_EXCEEDED.getCode(), "验证码发送过于频繁，请60秒后重试");
        }

        String code = RandomUtil.randomNumbers(6);

        cacheHelper.set(SMS_CODE_KEY + phone, code, 5, TimeUnit.MINUTES);

        log.info("发送短信验证码: phone={}, code={}, deviceId={}", phone, code, deviceId);
    }

    @Override
    public boolean verifyCode(String phone, String code) {
        if (StrUtil.isBlank(phone) || StrUtil.isBlank(code)) {
            return false;
        }

        String cachedCode = cacheHelper.get(SMS_CODE_KEY + phone);
        if (cachedCode == null) {
            return false;
        }

        return code.equals(cachedCode);
    }

    @Override
    public void removeCode(String phone) {
        cacheHelper.delete(SMS_CODE_KEY + phone);
    }
}
