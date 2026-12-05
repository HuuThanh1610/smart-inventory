package com.thanhnh.smartinventory.inbound.dto;

import com.thanhnh.smartinventory.inbound.domain.GoodsReceipt;
import com.thanhnh.smartinventory.inbound.domain.GoodsReceiptStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record GoodsReceiptResponse(
        UUID id,
        UUID warehouseId,
        UUID purchaseOrderId,
        String poNumber,
        String grnNumber,
        UUID receivingLocationId,
        String receivingLocationCode,
        String receivedBy,
        Instant receivedAt,
        GoodsReceiptStatus status,
        String note,
        List<GoodsReceiptItemResponse> items
) {
    public static GoodsReceiptResponse from(GoodsReceipt receipt) {
        return new GoodsReceiptResponse(
                receipt.getId(),
                receipt.getWarehouse().getId(),
                receipt.getPurchaseOrder().getId(),
                receipt.getPurchaseOrder().getPoNumber(),
                receipt.getGrnNumber(),
                receipt.getReceivingLocation().getId(),
                receipt.getReceivingLocation().getCode(),
                receipt.getReceivedBy(),
                receipt.getReceivedAt(),
                receipt.getStatus(),
                receipt.getNote(),
                receipt.getItems().stream().map(GoodsReceiptItemResponse::from).toList()
        );
    }

    public static GoodsReceiptResponse summary(GoodsReceipt receipt) {
        return new GoodsReceiptResponse(
                receipt.getId(),
                receipt.getWarehouse().getId(),
                receipt.getPurchaseOrder().getId(),
                receipt.getPurchaseOrder().getPoNumber(),
                receipt.getGrnNumber(),
                receipt.getReceivingLocation().getId(),
                receipt.getReceivingLocation().getCode(),
                receipt.getReceivedBy(),
                receipt.getReceivedAt(),
                receipt.getStatus(),
                receipt.getNote(),
                List.of()
        );
    }
}
