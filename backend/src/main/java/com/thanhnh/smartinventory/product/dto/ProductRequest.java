package com.thanhnh.smartinventory.product.dto;

import com.thanhnh.smartinventory.product.domain.ProductStatus;
import com.thanhnh.smartinventory.product.domain.TrackingType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Size(max = 80) String sku,
        @NotBlank @Size(max = 80) String barcode,
        @NotBlank @Size(max = 255) String name,
        String description,
        @NotBlank @Size(max = 20) String unitOfMeasure,
        @NotNull TrackingType trackingType,
        BigDecimal minStockLevel,
        ProductStatus status
) {
}
