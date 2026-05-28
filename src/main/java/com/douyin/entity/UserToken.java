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
@TableName("user_token")
public class UserToken implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String token;

    private String refreshToken;

    private String deviceId;

    private Date expireTime;

    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
}
