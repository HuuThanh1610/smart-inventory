package com.thanhnh.smartinventory.auth.service;

import com.thanhnh.smartinventory.auth.domain.User;
import com.thanhnh.smartinventory.auth.domain.UserRole;
import com.thanhnh.smartinventory.auth.repository.UserRepository;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.repository.WarehouseRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthenticatedUserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final WarehouseRepository warehouseRepository;

    public AuthenticatedUserService(UserRepository userRepository, WarehouseRepository warehouseRepository) {
        this.userRepository = userRepository;
        this.warehouseRepository = warehouseRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsernameWithWarehouses(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return toAuthenticated(user);
    }

    @Transactional(readOnly = true)
    public AuthenticatedUser loadById(UUID id) {
        User user = userRepository.findByIdWithWarehouses(id)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return toAuthenticated(user);
    }

    public AuthenticatedUser toAuthenticated(User user) {
        Set<UUID> warehouseIds;
        if (user.getRole() == UserRole.SUPER_ADMIN) {
            warehouseIds = warehouseRepository.findAllActive().stream()
                    .map(Warehouse::getId)
                    .collect(Collectors.toSet());
        } else {
            warehouseIds = user.getWarehouses().stream()
                    .filter(warehouse -> !warehouse.isDeleted())
                    .map(Warehouse::getId)
                    .collect(Collectors.toSet());
        }
        return new AuthenticatedUser(
                user.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.isActive(),
                warehouseIds
        );
    }
}
