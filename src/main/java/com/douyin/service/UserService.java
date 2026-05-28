package com.douyin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.douyin.dto.CarrierLoginDTO;
import com.douyin.dto.LoginDTO;
import com.douyin.dto.PasswordLoginDTO;
import com.douyin.entity.User;
import com.douyin.vo.LoginVO;

public interface UserService extends IService<User> {

    void sendCode(String phone, String deviceId, String ip);

    LoginVO loginByPhone(LoginDTO loginDTO, String deviceId, String ip, String userAgent);

    LoginVO loginByCarrier(CarrierLoginDTO dto, String ip, String userAgent);

    LoginVO loginByPassword(PasswordLoginDTO dto, String ip, String userAgent);

    User getUserByPhone(String phone);

    User registerUser(String phone, String ip);
}
