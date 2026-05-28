package com.douyin.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginVO {

    private String token;

    private String refreshToken;

    private Long userId;

    private String phone;

    private String nickname;

    private String avatar;

    private Boolean isNewUser;
}
