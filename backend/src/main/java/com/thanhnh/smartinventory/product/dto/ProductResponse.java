package com.thanhnh.smartinventory.product.dto;

import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.product.domain.ProductStatus;
import com.thanhnh.smartinventory.product.domain.TrackingType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String sku,
        String barcode,
        String name,
        String description,
        String unitOfMeasure,
        TrackingType trackingType,
        BigDecimal minStockLevel,
        ProductStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getBarcode(),
                product.getName(),
                product.getDescription(),
                product.getUnitOfMeasure(),
                product.getTrackingType(),
                product.getMinStockLevel(),
                product.getStatus(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
