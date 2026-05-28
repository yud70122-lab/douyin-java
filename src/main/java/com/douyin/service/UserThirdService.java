package com.douyin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.douyin.entity.UserThird;
import com.douyin.vo.LoginVO;

public interface UserThirdService extends IService<UserThird> {

    LoginVO loginOrRegister(String type, String code, String deviceId, String ip, String userAgent);

    UserThird getByOpenidAndType(String openid, String type);

    void bindUser(Long userId, String type, String openid);
}
