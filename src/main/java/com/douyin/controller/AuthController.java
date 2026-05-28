package com.douyin.controller;

import com.douyin.common.annotation.RateLimiter;
import com.douyin.common.result.Result;
import com.douyin.common.utils.IpUtils;
import com.douyin.dto.CarrierLoginDTO;
import com.douyin.dto.LoginDTO;
import com.douyin.dto.PasswordLoginDTO;
import com.douyin.dto.RefreshTokenDTO;
import com.douyin.dto.ThirdLoginDTO;
import com.douyin.service.UserService;
import com.douyin.service.UserThirdService;
import com.douyin.service.UserTokenService;
import com.douyin.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Validated
public class AuthController {

    private final UserService userService;
    private final UserTokenService userTokenService;
    private final UserThirdService userThirdService;

    @PostMapping("/send-code")
    @RateLimiter(limit = 1, timeWindow = 60, timeUnit = TimeUnit.SECONDS)
    public Result<String> sendCode(
            @RequestParam @NotBlank(message = "手机号不能为空")
            @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确") String phone,
            @RequestParam(required = false) String deviceId,
            HttpServletRequest request) {

        String ip = IpUtils.getIpAddr(request);
        log.info("发送短信验证码: phone={}, deviceId={}, ip={}", phone, deviceId, ip);

        userService.sendCode(phone, deviceId, ip);
        return Result.success("验证码已发送");
    }

    @PostMapping("/login/phone")
    public Result<LoginVO> loginByPhone(@Valid @RequestBody LoginDTO loginDTO, HttpServletRequest request) {
        String ip = IpUtils.getIpAddr(request);
        String userAgent = request.getHeader("User-Agent");

        log.info("手机号登录: phone={}, deviceId={}, ip={}", loginDTO.getPhone(), loginDTO.getDeviceId(), ip);

        LoginVO loginVO = userService.loginByPhone(loginDTO, loginDTO.getDeviceId(), ip, userAgent);
        return Result.success(loginVO);
    }

    @PostMapping("/login/carrier")
    public Result<LoginVO> loginByCarrier(@Valid @RequestBody CarrierLoginDTO dto, HttpServletRequest request) {
        String ip = IpUtils.getIpAddr(request);
        String userAgent = request.getHeader("User-Agent");

        log.info("一键登录: phone={}, deviceId={}, ip={}", dto.getPhone(), dto.getDeviceId(), ip);

        LoginVO loginVO = userService.loginByCarrier(dto, ip, userAgent);
        return Result.success(loginVO);
    }

    @PostMapping("/login/password")
    public Result<LoginVO> loginByPassword(@Valid @RequestBody PasswordLoginDTO dto, HttpServletRequest request) {
        String ip = IpUtils.getIpAddr(request);
        String userAgent = request.getHeader("User-Agent");

        log.info("密码登录: phone={}, deviceId={}, ip={}", dto.getPhone(), dto.getDeviceId(), ip);

        LoginVO loginVO = userService.loginByPassword(dto, ip, userAgent);
        return Result.success(loginVO);
    }

    @PostMapping("/login/third")
    public Result<LoginVO> loginByThird(@Valid @RequestBody ThirdLoginDTO dto, HttpServletRequest request) {
        String ip = IpUtils.getIpAddr(request);
        String userAgent = request.getHeader("User-Agent");

        log.info("第三方登录: type={}, deviceId={}, ip={}", dto.getType(), dto.getDeviceId(), ip);

        LoginVO loginVO = userThirdService.loginOrRegister(dto.getType(), dto.getCode(),
                dto.getDeviceId(), ip, userAgent);
        return Result.success(loginVO);
    }

    @PostMapping("/refresh-token")
    public Result<LoginVO> refreshToken(@Valid @RequestBody RefreshTokenDTO dto, HttpServletRequest request) {
        log.info("刷新令牌: deviceId={}", dto.getDeviceId());

        LoginVO loginVO = userTokenService.refreshToken(dto.getRefreshToken(), dto.getDeviceId());
        return Result.success(loginVO);
    }

    @PostMapping("/logout")
    public Result<String> logout(@RequestHeader(value = "Authorization", required = false) String authHeader,
                                @RequestParam(required = false) String deviceId,
                                HttpServletRequest request) {
        String ip = IpUtils.getIpAddr(request);
        log.info("用户登出: deviceId={}, ip={}", deviceId, ip);

        if (deviceId != null && authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            userTokenService.removeTokenByDevice(null, deviceId);
        }
        return Result.success("已退出登录");
    }
}
