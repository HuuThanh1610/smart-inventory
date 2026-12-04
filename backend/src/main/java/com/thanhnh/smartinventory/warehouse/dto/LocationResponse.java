package com.thanhnh.smartinventory.warehouse.dto;

import com.thanhnh.smartinventory.warehouse.domain.Location;
import com.thanhnh.smartinventory.warehouse.domain.LocationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LocationResponse(
        UUID id,
        UUID warehouseId,
        UUID zoneId,
        String zoneCode,
        String code,
        String aisle,
        String rack,
        String shelf,
        String bin,
        BigDecimal maxCapacity,
        LocationStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static LocationResponse from(Location location) {
        return new LocationResponse(
                location.getId(),
                location.getWarehouse().getId(),
                location.getZone().getId(),
                location.getZone().getCode(),
                location.getCode(),
                location.getAisle(),
                location.getRack(),
                location.getShelf(),
                location.getBin(),
                location.getMaxCapacity(),
                location.getStatus(),
                location.getCreatedAt(),
                location.getUpdatedAt()
        );
    }
}
