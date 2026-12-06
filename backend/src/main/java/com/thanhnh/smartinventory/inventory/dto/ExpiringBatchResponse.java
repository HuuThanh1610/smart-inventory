package com.thanhnh.smartinventory.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ExpiringBatchResponse(
        UUID batchId,
        String batchNumber,
        UUID productId,
        String sku,
        String productName,
        LocalDate expiryDate,
        long daysUntilExpiry,
        BigDecimal quantityOnHand
) {
}
