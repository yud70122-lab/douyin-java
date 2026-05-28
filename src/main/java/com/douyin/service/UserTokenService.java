package com.douyin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.douyin.entity.UserToken;
import com.douyin.vo.LoginVO;

public interface UserTokenService extends IService<UserToken> {

    LoginVO refreshToken(String refreshToken, String deviceId);

    void saveToken(Long userId, String deviceId, String token, String refreshToken);

    void removeTokenByDevice(Long userId, String deviceId);

    void removeAllTokens(Long userId);
}
