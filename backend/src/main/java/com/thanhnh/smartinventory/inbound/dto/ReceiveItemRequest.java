package com.thanhnh.smartinventory.inbound.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ReceiveItemRequest(
        @NotNull UUID purchaseOrderItemId,
        @NotNull @DecimalMin(value = "0.001") BigDecimal receivedQty,
        @Size(max = 80) String batchNumber,
        LocalDate manufactureDate,
        LocalDate expiryDate
) {
}
