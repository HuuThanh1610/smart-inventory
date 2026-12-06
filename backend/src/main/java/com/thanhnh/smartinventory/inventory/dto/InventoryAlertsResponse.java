package com.thanhnh.smartinventory.inventory.dto;

import java.util.List;

public record InventoryAlertsResponse(
        List<LowStockItemResponse> lowStockItems,
        List<ExpiringBatchResponse> expiringBatches
) {
}
