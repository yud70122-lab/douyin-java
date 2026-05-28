package com.douyin.service;

public interface SmsService {

    void sendCode(String phone, String deviceId);

    boolean verifyCode(String phone, String code);

    void removeCode(String phone);
}
