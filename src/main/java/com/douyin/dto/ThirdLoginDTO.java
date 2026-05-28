package com.douyin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ThirdLoginDTO {

    @NotBlank(message = "第三方类型不能为空")
    private String type;

    @NotBlank(message = "授权码不能为空")
    private String code;

    private String deviceId;
}
