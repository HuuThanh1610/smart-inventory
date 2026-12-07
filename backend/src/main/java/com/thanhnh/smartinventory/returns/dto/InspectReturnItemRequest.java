package com.thanhnh.smartinventory.returns.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record InspectReturnItemRequest(
        @NotNull UUID itemId,
        @NotNull @DecimalMin(value = "0") BigDecimal goodQty,
        @NotNull @DecimalMin(value = "0") BigDecimal damagedQty,
        UUID restockLocationId
) {
}
