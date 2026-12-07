package com.thanhnh.smartinventory.returns.dto;

import com.thanhnh.smartinventory.returns.domain.ReturnDisposition;
import com.thanhnh.smartinventory.returns.domain.ReturnOrderItem;

import java.math.BigDecimal;
import java.util.UUID;

public record ReturnOrderItemResponse(
        UUID id,
        UUID productId,
        String sku,
        String productName,
        UUID batchId,
        String batchNumber,
        BigDecimal returnedQty,
        BigDecimal goodQty,
        BigDecimal damagedQty,
        UUID restockLocationId,
        String restockLocationCode,
        ReturnDisposition disposition
) {
    public static ReturnOrderItemResponse from(ReturnOrderItem item) {
        return new ReturnOrderItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getBatch() == null ? null : item.getBatch().getId(),
                item.getBatch() == null ? null : item.getBatch().getBatchNumber(),
                item.getReturnedQty(),
                item.getGoodQty(),
                item.getDamagedQty(),
                item.getRestockLocation() == null ? null : item.getRestockLocation().getId(),
                item.getRestockLocation() == null ? null : item.getRestockLocation().getCode(),
                item.getDisposition()
        );
    }
}
