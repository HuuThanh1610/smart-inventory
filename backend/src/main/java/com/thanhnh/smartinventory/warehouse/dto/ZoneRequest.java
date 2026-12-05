package com.thanhnh.smartinventory.warehouse.dto;

import com.thanhnh.smartinventory.warehouse.domain.ZoneStatus;
import com.thanhnh.smartinventory.warehouse.domain.ZoneType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ZoneRequest(
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 255) String name,
        @NotNull ZoneType type,
        ZoneStatus status
) {
}
