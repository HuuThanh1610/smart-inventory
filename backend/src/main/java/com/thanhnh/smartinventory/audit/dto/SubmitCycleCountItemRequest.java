package com.thanhnh.smartinventory.audit.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record SubmitCycleCountItemRequest(
        @NotNull UUID itemId,
        @NotNull @DecimalMin(value = "0") BigDecimal countedQty,
        @Size(max = 500) String note
) {
}
