package com.thanhnh.smartinventory.warehouse.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record BulkLocationRequest(
        @NotNull UUID zoneId,
        @NotBlank @Size(max = 20) String aisle,
        @NotBlank @Size(max = 20) String rack,
        @Min(1) @Max(20) int shelfCount,
        @Min(1) @Max(30) int binCount,
        BigDecimal maxCapacity
) {
}
