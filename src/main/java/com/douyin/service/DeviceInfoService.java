package com.douyin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.douyin.entity.DeviceInfo;
import com.douyin.vo.DeviceRiskVO;

public interface DeviceInfoService extends IService<DeviceInfo> {

    DeviceRiskVO getDeviceRisk(String deviceId, String osVersion, String model, String brand, String ip);

    boolean isBlackDevice(String deviceId);
}
