package com.thanhnh.smartinventory.auth.api;

import com.thanhnh.smartinventory.auth.dto.AuthResponse;
import com.thanhnh.smartinventory.auth.dto.LoginRequest;
import com.thanhnh.smartinventory.auth.dto.RefreshRequest;
import com.thanhnh.smartinventory.auth.dto.UserSummaryResponse;
import com.thanhnh.smartinventory.auth.service.AuthService;
import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Login successful", authService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok("Token refreshed", authService.refresh(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserSummaryResponse> me(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.ok(authService.me(user));
    }
}
