package com.thanhnh.smartinventory.inbound.dto;

import com.thanhnh.smartinventory.inbound.domain.PurchaseOrderItem;
import com.thanhnh.smartinventory.product.domain.TrackingType;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseOrderItemResponse(
        UUID id,
        UUID productId,
        String sku,
        String productName,
        TrackingType trackingType,
        BigDecimal orderedQty,
        BigDecimal receivedQty,
        BigDecimal remainingQty
) {
    public static PurchaseOrderItemResponse from(PurchaseOrderItem item) {
        return new PurchaseOrderItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getProduct().getTrackingType(),
                item.getOrderedQty(),
                item.getReceivedQty(),
                item.remainingQty()
        );
    }
}
