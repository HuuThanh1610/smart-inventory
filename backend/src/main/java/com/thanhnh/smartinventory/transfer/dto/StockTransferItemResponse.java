package com.thanhnh.smartinventory.transfer.dto;

import com.thanhnh.smartinventory.transfer.domain.StockTransferItem;

import java.math.BigDecimal;
import java.util.UUID;

public record StockTransferItemResponse(
        UUID id,
        UUID productId,
        String sku,
        String productName,
        UUID batchId,
        String batchNumber,
        UUID fromLocationId,
        String fromLocationCode,
        UUID toLocationId,
        String toLocationCode,
        BigDecimal quantity
) {
    public static StockTransferItemResponse from(StockTransferItem item) {
        return new StockTransferItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getBatch() == null ? null : item.getBatch().getId(),
                item.getBatch() == null ? null : item.getBatch().getBatchNumber(),
                item.getFromLocation().getId(),
                item.getFromLocation().getCode(),
                item.getToLocation() == null ? null : item.getToLocation().getId(),
                item.getToLocation() == null ? null : item.getToLocation().getCode(),
                item.getQuantity()
        );
    }
}
