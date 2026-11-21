package com.hotel.loyalty.identity.controller;

import com.hotel.loyalty.identity.common.Result;
import com.hotel.loyalty.identity.dto.LoginRequest;
import com.hotel.loyalty.identity.service.AuthService;
import com.hotel.loyalty.identity.vo.LoginResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login endpoint (public).
 *
 * @since 2.0
 */
@Tag(name = "Auth", description = "Login and token issuing")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Log in", description = "Returns a JWT. Use portal=admin for the manager portal.")
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }
}
