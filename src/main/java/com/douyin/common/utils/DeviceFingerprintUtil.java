package com.douyin.common.utils;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;

public class DeviceFingerprintUtil {

    public static String generate(String deviceId, String osVersion, String model, String brand) {
        StringBuilder sb = new StringBuilder();
        sb.append(StrUtil.nullToDefault(deviceId, ""));
        sb.append("|");
        sb.append(StrUtil.nullToDefault(osVersion, ""));
        sb.append("|");
        sb.append(StrUtil.nullToDefault(model, ""));
        sb.append("|");
        sb.append(StrUtil.nullToDefault(brand, ""));
        return DigestUtil.md5Hex(sb.toString());
    }

    public static String generate(String deviceId, String osVersion, String model, String brand, String ip, String userAgent) {
        StringBuilder sb = new StringBuilder();
        sb.append(StrUtil.nullToDefault(deviceId, ""));
        sb.append("|");
        sb.append(StrUtil.nullToDefault(osVersion, ""));
        sb.append("|");
        sb.append(StrUtil.nullToDefault(model, ""));
        sb.append("|");
        sb.append(StrUtil.nullToDefault(brand, ""));
        sb.append("|");
        sb.append(StrUtil.nullToDefault(ip, ""));
        sb.append("|");
        sb.append(StrUtil.nullToDefault(userAgent, ""));
        return DigestUtil.sha256Hex(sb.toString());
    }
}
