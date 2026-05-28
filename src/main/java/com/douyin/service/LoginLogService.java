package com.douyin.service;

public interface LoginLogService {

    void saveLoginLog(Long userId, String phone, String loginType, String ip,
                      String deviceId, String userAgent, Integer status, String remark);
}
