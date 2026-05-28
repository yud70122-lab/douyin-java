package com.douyin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.douyin.entity.LoginLog;
import com.douyin.mapper.LoginLogMapper;
import com.douyin.service.LoginLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Date;

@Slf4j
@Service
public class LoginLogServiceImpl extends ServiceImpl<LoginLogMapper, LoginLog> implements LoginLogService {

    @Override
    @Async
    public void saveLoginLog(Long userId, String phone, String loginType, String ip,
                             String deviceId, String userAgent, Integer status, String remark) {
        try {
            LoginLog loginLog = new LoginLog();
            loginLog.setUserId(userId);
            loginLog.setPhone(phone);
            loginLog.setLoginType(loginType);
            loginLog.setIp(ip);
            loginLog.setDeviceId(deviceId);
            loginLog.setUserAgent(truncate(userAgent, 500));
            loginLog.setStatus(status);
            loginLog.setRemark(truncate(remark, 255));
            loginLog.setCreateTime(new Date());
            save(loginLog);
        } catch (Exception e) {
            log.error("保存登录日志失败", e);
        }
    }

    private String truncate(String str, int maxLen) {
        if (str == null) {
            return null;
        }
        return str.length() > maxLen ? str.substring(0, maxLen) : str;
    }
}
