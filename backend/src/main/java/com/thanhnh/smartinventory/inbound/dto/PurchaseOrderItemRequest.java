package com.thanhnh.smartinventory.inbound.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseOrderItemRequest(
        @NotNull UUID productId,
        @NotNull @DecimalMin(value = "0.001", message = "Ordered quantity must be greater than 0") BigDecimal orderedQty
) {
}
