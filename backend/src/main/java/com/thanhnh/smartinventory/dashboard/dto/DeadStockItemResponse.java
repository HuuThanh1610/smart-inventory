package com.thanhnh.smartinventory.dashboard.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DeadStockItemResponse(
        UUID productId,
        String sku,
        String productName,
        BigDecimal totalOnHand,
        Instant lastShippedAt
) {
}
