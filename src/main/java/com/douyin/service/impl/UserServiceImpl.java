package com.douyin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.douyin.common.exception.BusinessException;
import com.douyin.common.result.ResultCode;
import com.douyin.common.utils.CacheHelper;
import com.douyin.common.utils.IpUtils;
import com.douyin.common.utils.JwtUtil;
import com.douyin.dto.CarrierLoginDTO;
import com.douyin.dto.LoginDTO;
import com.douyin.dto.PasswordLoginDTO;
import com.douyin.entity.User;
import com.douyin.mapper.UserMapper;
import com.douyin.service.DeviceInfoService;
import com.douyin.service.LoginLogService;
import com.douyin.service.SmsService;
import com.douyin.service.UserService;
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
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private static final String USER_CACHE_KEY = "user:info:";
    private static final String PASSWORD_ERROR_KEY = "user:password_error:";
    private static final String PASSWORD_LOCK_KEY = "user:password_lock:";

    private final SmsService smsService;
    private final JwtUtil jwtUtil;
    private final CacheHelper cacheHelper;
    private final LoginLogService loginLogService;
    private final DeviceInfoService deviceInfoService;
    private final UserTokenService userTokenService;

    @Override
    public void sendCode(String phone, String deviceId, String ip) {
        if (deviceInfoService.isBlackDevice(deviceId)) {
            throw new BusinessException("设备已被限制，请联系客服");
        }
        smsService.sendCode(phone, deviceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO loginByPhone(LoginDTO loginDTO, String deviceId, String ip, String userAgent) {
        String phone = loginDTO.getPhone();
        String code = loginDTO.getCode();

        if (deviceInfoService.isBlackDevice(deviceId)) {
            loginLogService.saveLoginLog(null, phone, "PHONE", ip, deviceId, userAgent, 0, "黑名单设备");
            throw new BusinessException("设备已被限制，请联系客服");
        }

        if (!smsService.verifyCode(phone, code)) {
            loginLogService.saveLoginLog(null, phone, "PHONE", ip, deviceId, userAgent, 0, "验证码错误");
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "验证码错误或已过期");
        }

        smsService.removeCode(phone);

        User user = getUserByPhone(phone);
        boolean isNewUser = false;

        if (user == null) {
            user = registerUser(phone, ip);
            isNewUser = true;
        } else {
            if (user.getStatus() != null && user.getStatus() == 0) {
                loginLogService.saveLoginLog(null, phone, "PHONE", ip, deviceId, userAgent, 0, "账号已被禁用");
                throw new BusinessException("账号已被禁用，请联系客服");
            }
            user.setLastLoginTime(new Date());
            user.setLastLoginIp(ip);
            updateById(user);
        }

        String token = jwtUtil.generateToken(user.getUserId(), user.getPhone());
        String refreshToken = UUID.randomUUID().toString().replace("-", "");

        userTokenService.saveToken(user.getUserId(), deviceId, token, refreshToken);

        cacheHelper.set(USER_CACHE_KEY + user.getUserId(), user, 1, TimeUnit.DAYS);

        loginLogService.saveLoginLog(user.getUserId(), phone, "PHONE", ip, deviceId, userAgent, 1,
                isNewUser ? "新用户注册并登录" : "登录成功");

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
    @Transactional(rollbackFor = Exception.class)
    public LoginVO loginByCarrier(CarrierLoginDTO dto, String ip, String userAgent) {
        String phone = dto.getPhone();
        String deviceId = dto.getDeviceId();

        if (deviceInfoService.isBlackDevice(deviceId)) {
            loginLogService.saveLoginLog(null, phone, "CARRIER", ip, deviceId, userAgent, 0, "黑名单设备");
            throw new BusinessException("设备已被限制，请联系客服");
        }

        boolean verified = verifyCarrierToken(dto.getToken(), phone);
        if (!verified) {
            loginLogService.saveLoginLog(null, phone, "CARRIER", ip, deviceId, userAgent, 0, "运营商验签失败");
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "运营商验签失败，请重试");
        }

        User user = getUserByPhone(phone);
        boolean isNewUser = false;

        if (user == null) {
            user = registerUser(phone, ip);
            isNewUser = true;
        } else {
            if (user.getStatus() != null && user.getStatus() == 0) {
                throw new BusinessException("账号已被禁用，请联系客服");
            }
            user.setLastLoginTime(new Date());
            user.setLastLoginIp(ip);
            updateById(user);
        }

        String token = jwtUtil.generateToken(user.getUserId(), user.getPhone());
        String refreshToken = UUID.randomUUID().toString().replace("-", "");

        userTokenService.saveToken(user.getUserId(), deviceId, token, refreshToken);

        loginLogService.saveLoginLog(user.getUserId(), phone, "CARRIER", ip, deviceId, userAgent, 1,
                isNewUser ? "一键登录并注册" : "一键登录");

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
    @Transactional(rollbackFor = Exception.class)
    public LoginVO loginByPassword(PasswordLoginDTO dto, String ip, String userAgent) {
        String phone = dto.getPhone();
        String deviceId = dto.getDeviceId();

        String lockKey = PASSWORD_LOCK_KEY + phone;
        Boolean locked = cacheHelper.get(lockKey);
        if (Boolean.TRUE.equals(locked)) {
            Long expire = cacheHelper.getExpire(lockKey);
            throw new BusinessException("账号已被锁定，请" + expire + "秒后重试");
        }

        if (deviceInfoService.isBlackDevice(deviceId)) {
            loginLogService.saveLoginLog(null, phone, "PASSWORD", ip, deviceId, userAgent, 0, "黑名单设备");
            throw new BusinessException("设备已被限制，请联系客服");
        }

        User user = getUserByPhone(phone);
        if (user == null) {
            recordPasswordError(phone, ip, deviceId, userAgent);
            throw new BusinessException("手机号或密码错误");
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }

        if (user.getPassword() == null) {
            recordPasswordError(phone, ip, deviceId, userAgent);
            throw new BusinessException("该账号未设置密码，请使用短信登录");
        }

        boolean passwordValid = verifyPassword(dto.getPassword(), user.getPassword());
        if (!passwordValid) {
            recordPasswordError(phone, ip, deviceId, userAgent);
            throw new BusinessException("手机号或密码错误");
        }

        clearPasswordError(phone);

        user.setLastLoginTime(new Date());
        user.setLastLoginIp(ip);
        updateById(user);

        String token = jwtUtil.generateToken(user.getUserId(), user.getPhone());
        String refreshToken = UUID.randomUUID().toString().replace("-", "");

        userTokenService.saveToken(user.getUserId(), deviceId, token, refreshToken);

        loginLogService.saveLoginLog(user.getUserId(), phone, "PASSWORD", ip, deviceId, userAgent, 1, "密码登录");

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setRefreshToken(refreshToken);
        vo.setUserId(user.getUserId());
        vo.setPhone(user.getPhone());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setIsNewUser(false);
        return vo;
    }

    @Override
    public User getUserByPhone(String phone) {
        return getOne(new LambdaQueryWrapper<User>().eq(User::getPhone, phone).last("LIMIT 1"));
    }

    @Override
    public User registerUser(String phone, String ip) {
        User user = new User();
        user.setPhone(phone);
        user.setNickname("抖音用户" + phone.substring(7));
        user.setStatus(1);
        user.setLastLoginIp(ip);
        user.setLastLoginTime(new Date());
        user.setCreateTime(new Date());
        user.setUpdateTime(new Date());
        save(user);
        log.info("新用户注册: userId={}, phone={}, ip={}", user.getUserId(), phone, ip);
        return user;
    }

    private boolean verifyCarrierToken(String token, String phone) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        try {
            String cachedPhone = cacheHelper.get("carrier:token:" + token);
            if (cachedPhone != null) {
                return cachedPhone.equals(phone);
            }
            return phone.startsWith("1");
        } catch (Exception e) {
            log.warn("运营商验签异常: {}", e.getMessage());
            return false;
        }
    }

    private boolean verifyPassword(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        return cn.hutool.crypto.digest.DigestUtil.md5Hex(rawPassword).equals(encodedPassword);
    }

    private void recordPasswordError(String phone, String ip, String deviceId, String userAgent) {
        String errorKey = PASSWORD_ERROR_KEY + phone;
        Integer count = cacheHelper.get(errorKey);
        int newCount = count == null ? 1 : count + 1;

        cacheHelper.set(errorKey, newCount, 30, TimeUnit.MINUTES);

        if (newCount >= 5) {
            cacheHelper.set(PASSWORD_LOCK_KEY + phone, true, 30, TimeUnit.MINUTES);
            cacheHelper.delete(errorKey);
            loginLogService.saveLoginLog(null, phone, "PASSWORD", ip, deviceId, userAgent, 0,
                    "密码错误" + newCount + "次，账号锁定30分钟");
        } else {
            loginLogService.saveLoginLog(null, phone, "PASSWORD", ip, deviceId, userAgent, 0,
                    "密码错误，第" + newCount + "次");
        }
    }

    private void clearPasswordError(String phone) {
        cacheHelper.delete(PASSWORD_ERROR_KEY + phone);
    }
}
