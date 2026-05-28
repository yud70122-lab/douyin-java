package com.douyin.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeviceRiskVO {

    private String deviceId;

    private String deviceFingerprint;

    private Integer riskLevel;

    private Boolean isBlack;

    private String riskMessage;
}
