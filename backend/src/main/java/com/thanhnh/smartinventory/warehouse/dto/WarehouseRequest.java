package com.thanhnh.smartinventory.warehouse.dto;

import com.thanhnh.smartinventory.warehouse.domain.WarehouseStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WarehouseRequest(
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 500) String address,
        WarehouseStatus status
) {
}
