package com.thanhnh.smartinventory.inventory.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record InventorySummaryResponse(
        UUID productId,
        String sku,
        String productName,
        String unitOfMeasure,
        BigDecimal totalOnHand,
        BigDecimal totalAllocated,
        BigDecimal totalAvailable,
        BigDecimal minStockLevel,
        boolean lowStock
) {
}
