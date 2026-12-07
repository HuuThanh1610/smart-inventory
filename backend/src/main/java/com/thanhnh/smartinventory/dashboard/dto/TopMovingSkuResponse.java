package com.thanhnh.smartinventory.dashboard.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TopMovingSkuResponse(
        UUID productId,
        String sku,
        String productName,
        BigDecimal shippedQty
) {
}
