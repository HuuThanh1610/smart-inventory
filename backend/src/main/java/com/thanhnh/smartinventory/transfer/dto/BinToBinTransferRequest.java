package com.thanhnh.smartinventory.transfer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record BinToBinTransferRequest(
        @NotNull UUID productId,
        UUID batchId,
        @NotNull UUID fromLocationId,
        @NotNull UUID toLocationId,
        @NotNull @DecimalMin(value = "0.001", message = "Quantity must be greater than 0") BigDecimal quantity,
        @Size(max = 500) String note
) {
}
