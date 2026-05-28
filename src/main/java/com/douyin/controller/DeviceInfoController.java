package com.douyin.controller;

import com.douyin.common.result.Result;
import com.douyin.common.utils.IpUtils;
import com.douyin.service.DeviceInfoService;
import com.douyin.vo.DeviceRiskVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/common")
@RequiredArgsConstructor
@Validated
public class DeviceInfoController {

    private final DeviceInfoService deviceInfoService;

    @GetMapping("/device-info")
    public Result<DeviceRiskVO> getDeviceInfo(
            @RequestParam @NotBlank(message = "deviceId不能为空") String deviceId,
            @RequestParam(required = false) String osVersion,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String brand,
            HttpServletRequest request) {

        String ip = IpUtils.getIpAddr(request);
        log.info("设备信息采集: deviceId={}, ip={}", deviceId, ip);

        DeviceRiskVO riskVO = deviceInfoService.getDeviceRisk(deviceId, osVersion, model, brand, ip);
        return Result.success(riskVO);
    }
}
