package com.enterprise.portal.service;

import com.enterprise.portal.dto.request.LoginRequest;
import com.enterprise.portal.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse login(LoginRequest request);
}
