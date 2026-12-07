package com.thanhnh.smartinventory.outbound.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record ScanPackRequest(
        @NotBlank String barcodeOrSku,
        @DecimalMin(value = "0.001", message = "Quantity must be greater than 0") BigDecimal quantity
) {
    public BigDecimal resolvedQuantity() {
        return quantity == null ? BigDecimal.ONE : quantity;
    }
}
