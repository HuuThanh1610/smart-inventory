package com.thanhnh.smartinventory.auth.service;

import com.thanhnh.smartinventory.auth.domain.User;
import com.thanhnh.smartinventory.auth.domain.UserRole;
import com.thanhnh.smartinventory.auth.dto.AuthResponse;
import com.thanhnh.smartinventory.auth.dto.LoginRequest;
import com.thanhnh.smartinventory.auth.dto.RefreshRequest;
import com.thanhnh.smartinventory.auth.dto.UserSummaryResponse;
import com.thanhnh.smartinventory.auth.repository.UserRepository;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.common.security.JwtService;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.repository.WarehouseRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuthenticatedUserService authenticatedUserService;
    private final UserRepository userRepository;
    private final WarehouseRepository warehouseRepository;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AuthenticatedUserService authenticatedUserService,
            UserRepository userRepository,
            WarehouseRepository warehouseRepository
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.authenticatedUserService = authenticatedUserService;
        this.userRepository = userRepository;
        this.warehouseRepository = warehouseRepository;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );
        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        return issue(principal);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshRequest request) {
        try {
            Claims claims = jwtService.parse(request.refreshToken());
            if (!jwtService.isTokenType(claims, JwtService.TOKEN_TYPE_REFRESH)) {
                throw new BadCredentialsException("Invalid refresh token");
            }
            AuthenticatedUser user = authenticatedUserService.loadById(jwtService.extractUserId(claims));
            return issue(user);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BadCredentialsException("Invalid refresh token");
        }
    }

    @Transactional(readOnly = true)
    public UserSummaryResponse me(AuthenticatedUser user) {
        return toSummary(user);
    }

    private AuthResponse issue(AuthenticatedUser user) {
        return AuthResponse.of(
                jwtService.generateAccessToken(user),
                jwtService.generateRefreshToken(user),
                toSummary(user)
        );
    }

    private UserSummaryResponse toSummary(AuthenticatedUser user) {
        User persisted = userRepository.findByIdWithWarehouses(user.getId())
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        List<Warehouse> warehouses;
        if (user.getRole() == UserRole.SUPER_ADMIN) {
            warehouses = warehouseRepository.findAllActive();
        } else {
            warehouses = persisted.getWarehouses().stream()
                    .filter(warehouse -> !warehouse.isDeleted())
                    .sorted(Comparator.comparing(Warehouse::getCode))
                    .toList();
        }
        List<UserSummaryResponse.WarehouseBrief> briefs = warehouses.stream()
                .map(UserSummaryResponse.WarehouseBrief::from)
                .toList();
        return UserSummaryResponse.from(user, briefs);
    }

    public UUID currentUserId(AuthenticatedUser user) {
        return user.getId();
    }
}
