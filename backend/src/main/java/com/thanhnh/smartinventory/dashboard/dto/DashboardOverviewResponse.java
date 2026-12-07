package com.thanhnh.smartinventory.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardOverviewResponse(
        long totalSkusInStock,
        BigDecimal totalOnHand,
        BigDecimal totalAvailable,
        BigDecimal totalAllocated,
        long lowStockCount,
        long expiringBatchCount,
        BigDecimal warehouseUtilizationPercent,
        PendingTasksResponse pendingTasks,
        List<ChannelCountResponse> ordersByChannel,
        List<DailyFlowResponse> inboundOutboundTrend,
        List<TopMovingSkuResponse> topMovingSkus,
        List<DeadStockItemResponse> deadStock
) {
}
