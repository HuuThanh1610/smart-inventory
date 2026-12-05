package com.thanhnh.smartinventory.common.security;

import com.thanhnh.smartinventory.auth.domain.UserRole;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Getter
public class AuthenticatedUser implements UserDetails {

    private final UUID id;
    private final String username;
    private final String password;
    private final String email;
    private final String fullName;
    private final UserRole role;
    private final boolean active;
    private final Set<UUID> warehouseIds;
    private final Collection<? extends GrantedAuthority> authorities;

    public AuthenticatedUser(
            UUID id,
            String username,
            String password,
            String email,
            String fullName,
            UserRole role,
            boolean active,
            Set<UUID> warehouseIds
    ) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
        this.warehouseIds = Set.copyOf(warehouseIds);
        this.authorities = Set.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    public boolean canAccessWarehouse(UUID warehouseId) {
        if (role == UserRole.SUPER_ADMIN) {
            return true;
        }
        return warehouseId != null && warehouseIds.contains(warehouseId);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }

    public String getAuthoritiesAsCsv() {
        return authorities.stream().map(GrantedAuthority::getAuthority).collect(Collectors.joining(","));
    }
}
