package com.thanhnh.smartinventory.outbound.dto;

import com.thanhnh.smartinventory.outbound.domain.SalesOrderItem;
import com.thanhnh.smartinventory.product.domain.TrackingType;

import java.math.BigDecimal;
import java.util.UUID;

public record SalesOrderItemResponse(
        UUID id,
        UUID productId,
        String sku,
        String barcode,
        String productName,
        TrackingType trackingType,
        BigDecimal orderedQty,
        BigDecimal allocatedQty,
        BigDecimal pickedQty,
        BigDecimal packedQty
) {
    public static SalesOrderItemResponse from(SalesOrderItem item) {
        return new SalesOrderItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getBarcode(),
                item.getProduct().getName(),
                item.getProduct().getTrackingType(),
                item.getOrderedQty(),
                item.getAllocatedQty(),
                item.getPickedQty(),
                item.getPackedQty()
        );
    }
}
