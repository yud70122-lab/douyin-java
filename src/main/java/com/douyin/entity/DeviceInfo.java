package com.douyin.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("device_info")
public class DeviceInfo implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceId;

    private String osVersion;

    private String model;

    private String brand;

    private Integer isBlack;

    private Integer riskLevel;

    private String lastIp;

    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
}
