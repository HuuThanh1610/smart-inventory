package com.thanhnh.smartinventory.warehouse.dto;

import com.thanhnh.smartinventory.warehouse.domain.Zone;
import com.thanhnh.smartinventory.warehouse.domain.ZoneStatus;
import com.thanhnh.smartinventory.warehouse.domain.ZoneType;

import java.time.Instant;
import java.util.UUID;

public record ZoneResponse(
        UUID id,
        UUID warehouseId,
        String code,
        String name,
        ZoneType type,
        ZoneStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static ZoneResponse from(Zone zone) {
        return new ZoneResponse(
                zone.getId(),
                zone.getWarehouse().getId(),
                zone.getCode(),
                zone.getName(),
                zone.getType(),
                zone.getStatus(),
                zone.getCreatedAt(),
                zone.getUpdatedAt()
        );
    }
}
