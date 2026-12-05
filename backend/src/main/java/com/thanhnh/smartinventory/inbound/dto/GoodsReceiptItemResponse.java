package com.thanhnh.smartinventory.inbound.dto;

import com.thanhnh.smartinventory.inbound.domain.GoodsReceiptItem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record GoodsReceiptItemResponse(
        UUID id,
        UUID purchaseOrderItemId,
        UUID productId,
        String sku,
        String productName,
        UUID batchId,
        String batchNumber,
        LocalDate expiryDate,
        BigDecimal receivedQty
) {
    public static GoodsReceiptItemResponse from(GoodsReceiptItem item) {
        return new GoodsReceiptItemResponse(
                item.getId(),
                item.getPurchaseOrderItem().getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getBatch() == null ? null : item.getBatch().getId(),
                item.getBatch() == null ? null : item.getBatch().getBatchNumber(),
                item.getBatch() == null ? null : item.getBatch().getExpiryDate(),
                item.getReceivedQty()
        );
    }
}
