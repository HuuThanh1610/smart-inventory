package com.thanhnh.smartinventory.inventory.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record LowStockItemResponse(
        UUID productId,
        String sku,
        String productName,
        String unitOfMeasure,
        BigDecimal totalAvailable,
        BigDecimal minStockLevel
) {
}
