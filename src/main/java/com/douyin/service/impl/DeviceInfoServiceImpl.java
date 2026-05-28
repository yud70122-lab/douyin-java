package com.douyin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.douyin.common.utils.CacheHelper;
import com.douyin.common.utils.DeviceFingerprintUtil;
import com.douyin.entity.DeviceInfo;
import com.douyin.mapper.DeviceInfoMapper;
import com.douyin.service.DeviceInfoService;
import com.douyin.vo.DeviceRiskVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceInfoServiceImpl extends ServiceImpl<DeviceInfoMapper, DeviceInfo> implements DeviceInfoService {

    private static final String BLACKLIST_CACHE_KEY = "device:blacklist:";
    private static final String DEVICE_CACHE_KEY = "device:info:";

    private final CacheHelper cacheHelper;

    @Override
    public DeviceRiskVO getDeviceRisk(String deviceId, String osVersion, String model, String brand, String ip) {
        String fingerprint = DeviceFingerprintUtil.generate(deviceId, osVersion, model, brand);
        DeviceRiskVO vo = new DeviceRiskVO();
        vo.setDeviceId(deviceId);
        vo.setDeviceFingerprint(fingerprint);

        boolean isBlack = isBlackDevice(deviceId);
        vo.setIsBlack(isBlack);

        if (isBlack) {
            vo.setRiskLevel(99);
            vo.setRiskMessage("设备已被加入黑名单");
            return vo;
        }

        int riskLevel = calculateRiskLevel(osVersion, model, brand, ip);
        vo.setRiskLevel(riskLevel);

        if (riskLevel >= 80) {
            vo.setRiskMessage("高风险设备，请完成人机验证");
        } else if (riskLevel >= 50) {
            vo.setRiskMessage("中风险设备，请注意账号安全");
        } else {
            vo.setRiskMessage("正常设备");
        }

        saveOrUpdateDeviceInfo(deviceId, osVersion, model, brand, ip, riskLevel, isBlack);

        return vo;
    }

    @Override
    public boolean isBlackDevice(String deviceId) {
        if (deviceId == null) {
            return false;
        }
        String cacheKey = BLACKLIST_CACHE_KEY + deviceId;
        Boolean cached = cacheHelper.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        DeviceInfo device = getOne(new LambdaQueryWrapper<DeviceInfo>()
                .eq(DeviceInfo::getDeviceId, deviceId)
                .eq(DeviceInfo::getIsBlack, 1)
                .last("LIMIT 1"));

        boolean isBlack = device != null;
        cacheHelper.set(cacheKey, isBlack, 24, TimeUnit.HOURS);
        return isBlack;
    }

    private int calculateRiskLevel(String osVersion, String model, String brand, String ip) {
        int risk = 0;

        if (osVersion == null || osVersion.isEmpty()) {
            risk += 20;
        }
        if (model == null || model.isEmpty()) {
            risk += 15;
        }
        if (brand == null || brand.isEmpty()) {
            risk += 15;
        }

        if (osVersion != null && osVersion.toLowerCase().contains("root")) {
            risk += 30;
        }
        if (model != null && model.toLowerCase().contains("simulator")) {
            risk += 40;
        }
        if (brand != null && brand.toLowerCase().contains("unknown")) {
            risk += 20;
        }

        return Math.min(risk, 100);
    }

    private void saveOrUpdateDeviceInfo(String deviceId, String osVersion, String model, String brand,
                                        String ip, int riskLevel, boolean isBlack) {
        if (deviceId == null || deviceId.isEmpty()) {
            return;
        }

        DeviceInfo existing = cacheHelper.get(DEVICE_CACHE_KEY + deviceId);
        if (existing == null) {
            existing = getOne(new LambdaQueryWrapper<DeviceInfo>().eq(DeviceInfo::getDeviceId, deviceId).last("LIMIT 1"));
        }

        if (existing != null) {
            existing.setOsVersion(osVersion);
            existing.setModel(model);
            existing.setBrand(brand);
            existing.setLastIp(ip);
            existing.setRiskLevel(riskLevel);
            existing.setIsBlack(isBlack ? 1 : 0);
            updateById(existing);
        } else {
            DeviceInfo device = new DeviceInfo();
            device.setDeviceId(deviceId);
            device.setOsVersion(osVersion);
            device.setModel(model);
            device.setBrand(brand);
            device.setLastIp(ip);
            device.setRiskLevel(riskLevel);
            device.setIsBlack(isBlack ? 1 : 0);
            device.setCreateTime(new Date());
            save(device);
        }

        cacheHelper.set(DEVICE_CACHE_KEY + deviceId, existing, 1, TimeUnit.HOURS);
    }
}
