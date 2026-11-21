package com.hotel.loyalty.identity.service;

import com.hotel.loyalty.identity.dto.LoginRequest;
import com.hotel.loyalty.identity.vo.LoginResponse;

/**
 * Login: checks credentials, runs the login chain and issues a JWT.
 *
 * @since 2.0
 */
public interface AuthService {

    /**
     * Authenticates a user.
     *
     * @param request uid, password and portal
     * @return token and landing path
     * @throws org.springframework.security.authentication.BadCredentialsException on any failure
     */
    LoginResponse login(LoginRequest request);
}
