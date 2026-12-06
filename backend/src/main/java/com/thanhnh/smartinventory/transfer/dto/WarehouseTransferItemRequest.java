package com.thanhnh.smartinventory.transfer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record WarehouseTransferItemRequest(
        @NotNull UUID productId,
        UUID batchId,
        @NotNull UUID fromLocationId,
        UUID toLocationId,
        @NotNull @DecimalMin(value = "0.001", message = "Quantity must be greater than 0") BigDecimal quantity
) {
}
