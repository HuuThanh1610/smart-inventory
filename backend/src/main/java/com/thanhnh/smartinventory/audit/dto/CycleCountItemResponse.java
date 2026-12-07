package com.thanhnh.smartinventory.audit.dto;

import com.thanhnh.smartinventory.audit.domain.CycleCountItem;

import java.math.BigDecimal;
import java.util.UUID;

public record CycleCountItemResponse(
        UUID id,
        UUID locationId,
        String locationCode,
        UUID productId,
        String sku,
        String productName,
        UUID batchId,
        String batchNumber,
        BigDecimal systemQty,
        BigDecimal countedQty,
        BigDecimal varianceQty,
        String note
) {
    public static CycleCountItemResponse from(CycleCountItem item, boolean hideSystemQty) {
        return new CycleCountItemResponse(
                item.getId(),
                item.getLocation().getId(),
                item.getLocation().getCode(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getBatch() == null ? null : item.getBatch().getId(),
                item.getBatch() == null ? null : item.getBatch().getBatchNumber(),
                hideSystemQty ? null : item.getSystemQty(),
                item.getCountedQty(),
                hideSystemQty ? null : item.getVarianceQty(),
                item.getNote()
        );
    }
}
