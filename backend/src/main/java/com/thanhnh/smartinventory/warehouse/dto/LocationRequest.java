package com.thanhnh.smartinventory.warehouse.dto;

import com.thanhnh.smartinventory.warehouse.domain.LocationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record LocationRequest(
        @NotNull UUID zoneId,
        @NotBlank @Size(max = 80) String code,
        @Size(max = 20) String aisle,
        @Size(max = 20) String rack,
        @Size(max = 20) String shelf,
        @Size(max = 20) String bin,
        BigDecimal maxCapacity,
        LocationStatus status
) {
}
