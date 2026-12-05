package com.thanhnh.smartinventory.common.security;

import com.thanhnh.smartinventory.auth.domain.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class WarehouseContext {

    public static final String WAREHOUSE_HEADER = "X-Warehouse-Id";

    private WarehouseContext() {
    }

    public static Optional<AuthenticatedUser> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            return Optional.empty();
        }
        return Optional.of(user);
    }

    public static Optional<String> currentUsername() {
        return currentUser().map(AuthenticatedUser::getUsername);
    }

    public static boolean isSuperAdmin() {
        return currentUser().map(user -> user.getRole() == UserRole.SUPER_ADMIN).orElse(false);
    }

    public static Set<UUID> allowedWarehouseIds() {
        return currentUser().map(AuthenticatedUser::getWarehouseIds).orElse(Set.of());
    }
}
