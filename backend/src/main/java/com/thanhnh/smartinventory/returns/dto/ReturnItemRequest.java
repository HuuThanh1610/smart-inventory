package com.thanhnh.smartinventory.returns.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record ReturnItemRequest(
        @NotNull UUID productId,
        UUID batchId,
        @NotNull @DecimalMin(value = "0.001", message = "Returned quantity must be greater than 0") BigDecimal returnedQty
) {
}
