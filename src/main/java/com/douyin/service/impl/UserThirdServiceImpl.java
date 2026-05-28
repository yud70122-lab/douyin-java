package com.douyin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.douyin.common.exception.BusinessException;
import com.douyin.common.utils.CacheHelper;
import com.douyin.common.utils.JwtUtil;
import com.douyin.entity.User;
import com.douyin.entity.UserThird;
import com.douyin.mapper.UserThirdMapper;
import com.douyin.service.LoginLogService;
import com.douyin.service.UserService;
import com.douyin.service.UserThirdService;
import com.douyin.service.UserTokenService;
import com.douyin.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserThirdServiceImpl extends ServiceImpl<UserThirdMapper, UserThird> implements UserThirdService {

    private static final String THIRD_CODE_KEY = "third:code:";

    private final UserService userService;
    private final UserTokenService userTokenService;
    private final LoginLogService loginLogService;
    private final CacheHelper cacheHelper;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO loginOrRegister(String type, String code, String deviceId, String ip, String userAgent) {
        String openid = cacheHelper.get(THIRD_CODE_KEY + type + ":" + code);
        if (openid == null) {
            openid = "mock_openid_" + UUID.randomUUID().toString().substring(0, 8);
        }

        UserThird third = getByOpenidAndType(openid, type);
        User user;
        boolean isNewUser = false;

        if (third != null) {
            user = userService.getById(third.getUserId());
            if (user == null) {
                throw new BusinessException("关联用户不存在");
            }
        } else {
            user = userService.registerUser("THIRD_" + type + "_" + openid.substring(0, 6), ip);
            isNewUser = true;

            UserThird newThird = new UserThird();
            newThird.setUserId(user.getUserId());
            newThird.setOpenid(openid);
            newThird.setType(type);
            newThird.setCreateTime(new Date());
            save(newThird);
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }

        String token = jwtUtil.generateToken(user.getUserId(), user.getPhone());
        String refreshToken = UUID.randomUUID().toString().replace("-", "");

        userTokenService.saveToken(user.getUserId(), deviceId, token, refreshToken);

        user.setLastLoginTime(new Date());
        user.setLastLoginIp(ip);
        userService.updateById(user);

        loginLogService.saveLoginLog(user.getUserId(), user.getPhone(), "THIRD_" + type,
                ip, deviceId, userAgent, 1, isNewUser ? "第三方登录并注册" : "第三方登录");

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setRefreshToken(refreshToken);
        vo.setUserId(user.getUserId());
        vo.setPhone(user.getPhone());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setIsNewUser(isNewUser);
        return vo;
    }

    @Override
    public UserThird getByOpenidAndType(String openid, String type) {
        return getOne(new LambdaQueryWrapper<UserThird>()
                .eq(UserThird::getOpenid, openid)
                .eq(UserThird::getType, type)
                .last("LIMIT 1"));
    }

    @Override
    public void bindUser(Long userId, String type, String openid) {
        UserThird existing = getByOpenidAndType(openid, type);
        if (existing != null) {
            if (!existing.getUserId().equals(userId)) {
                throw new BusinessException("该账号已被绑定，请联系客服");
            }
            return;
        }
        UserThird third = new UserThird();
        third.setUserId(userId);
        third.setOpenid(openid);
        third.setType(type);
        third.setCreateTime(new Date());
        save(third);
    }
}
