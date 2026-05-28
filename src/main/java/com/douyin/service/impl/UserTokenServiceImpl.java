package com.douyin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.douyin.common.exception.BusinessException;
import com.douyin.common.result.ResultCode;
import com.douyin.common.utils.CacheHelper;
import com.douyin.common.utils.JwtUtil;
import com.douyin.entity.User;
import com.douyin.entity.UserToken;
import com.douyin.mapper.UserTokenMapper;
import com.douyin.service.UserService;
import com.douyin.service.UserTokenService;
import com.douyin.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserTokenServiceImpl extends ServiceImpl<UserTokenMapper, UserToken> implements UserTokenService {

    private static final String REFRESH_TOKEN_KEY = "user:refresh_token:";

    private final JwtUtil jwtUtil;
    private final CacheHelper cacheHelper;
    private final UserService userService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO refreshToken(String refreshToken, String deviceId) {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "refreshToken不能为空");
        }

        Long userId = cacheHelper.get(REFRESH_TOKEN_KEY + refreshToken);
        if (userId == null) {
            UserToken tokenRecord = getOne(new LambdaQueryWrapper<UserToken>()
                    .eq(UserToken::getRefreshToken, refreshToken)
                    .last("LIMIT 1"));

            if (tokenRecord == null || tokenRecord.getExpireTime().before(new Date())) {
                throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "刷新令牌已过期，请重新登录");
            }
            userId = tokenRecord.getUserId();
        }

        User user = userService.getById(userId);
        if (user == null || (user.getStatus() != null && user.getStatus() == 0)) {
            throw new BusinessException("账号状态异常，请重新登录");
        }

        removeTokenByDevice(userId, deviceId);

        String newToken = jwtUtil.generateToken(userId, user.getPhone());
        String newRefreshToken = java.util.UUID.randomUUID().toString().replace("-", "");

        saveToken(userId, deviceId, newToken, newRefreshToken);

        user.setLastLoginTime(new Date());
        userService.updateById(user);

        cacheHelper.set(REFRESH_TOKEN_KEY + newRefreshToken, userId, 7, TimeUnit.DAYS);
        cacheHelper.delete(REFRESH_TOKEN_KEY + refreshToken);

        LoginVO vo = new LoginVO();
        vo.setToken(newToken);
        vo.setRefreshToken(newRefreshToken);
        vo.setUserId(userId);
        vo.setPhone(user.getPhone());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setIsNewUser(false);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveToken(Long userId, String deviceId, String token, String refreshToken) {
        if (deviceId != null && !deviceId.isEmpty()) {
            List<UserToken> existing = list(new LambdaQueryWrapper<UserToken>()
                    .eq(UserToken::getUserId, userId)
                    .eq(UserToken::getDeviceId, deviceId));
            removeBatchByIds(existing);
        }

        UserToken userToken = new UserToken();
        userToken.setUserId(userId);
        userToken.setDeviceId(deviceId);
        userToken.setToken(token);
        userToken.setRefreshToken(refreshToken);
        userToken.setExpireTime(new Date(System.currentTimeMillis() + jwtUtil.getExpireSeconds() * 1000L));
        userToken.setCreateTime(new Date());
        save(userToken);

        cacheHelper.set(REFRESH_TOKEN_KEY + refreshToken, userId, 7, TimeUnit.DAYS);
    }

    @Override
    public void removeTokenByDevice(Long userId, String deviceId) {
        if (deviceId == null || deviceId.isEmpty()) {
            return;
        }
        List<UserToken> tokens = list(new LambdaQueryWrapper<UserToken>()
                .eq(UserToken::getUserId, userId)
                .eq(UserToken::getDeviceId, deviceId));
        for (UserToken t : tokens) {
            cacheHelper.delete(REFRESH_TOKEN_KEY + t.getRefreshToken());
        }
        removeBatchByIds(tokens);
    }

    @Override
    public void removeAllTokens(Long userId) {
        List<UserToken> tokens = list(new LambdaQueryWrapper<UserToken>()
                .eq(UserToken::getUserId, userId));
        for (UserToken t : tokens) {
            cacheHelper.delete(REFRESH_TOKEN_KEY + t.getRefreshToken());
        }
        removeBatchByIds(tokens);
    }
}
