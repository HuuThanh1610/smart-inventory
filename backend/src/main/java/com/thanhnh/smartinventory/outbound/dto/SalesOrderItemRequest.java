package com.thanhnh.smartinventory.outbound.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record SalesOrderItemRequest(
        @NotNull UUID productId,
        @NotNull @DecimalMin(value = "0.001", message = "Ordered quantity must be greater than 0") BigDecimal orderedQty
) {
}
