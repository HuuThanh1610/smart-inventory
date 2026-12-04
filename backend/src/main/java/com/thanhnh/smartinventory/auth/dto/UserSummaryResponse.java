package com.thanhnh.smartinventory.auth.dto;

import com.thanhnh.smartinventory.auth.domain.UserRole;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;

import java.util.List;
import java.util.UUID;

public record UserSummaryResponse(
        UUID id,
        String username,
        String email,
        String fullName,
        UserRole role,
        List<UUID> warehouseIds,
        List<WarehouseBrief> warehouses
) {
    public record WarehouseBrief(UUID id, String code, String name, String status) {
        public static WarehouseBrief from(Warehouse warehouse) {
            return new WarehouseBrief(
                    warehouse.getId(),
                    warehouse.getCode(),
                    warehouse.getName(),
                    warehouse.getStatus().name()
            );
        }
    }

    public static UserSummaryResponse from(AuthenticatedUser user, List<WarehouseBrief> warehouses) {
        return new UserSummaryResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getWarehouseIds().stream().toList(),
                warehouses
        );
    }
}
