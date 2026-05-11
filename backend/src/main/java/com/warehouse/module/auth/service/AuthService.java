package com.warehouse.module.auth.service;

import com.warehouse.module.auth.dto.LoginRequest;
import com.warehouse.module.auth.dto.RegisterRequest;
import com.warehouse.module.auth.vo.LoginVO;

public interface AuthService {

    LoginVO login(LoginRequest request, String clientIp);

    void logout(String token);

    LoginVO refreshToken(String refreshToken);

    void register(RegisterRequest request);
}
