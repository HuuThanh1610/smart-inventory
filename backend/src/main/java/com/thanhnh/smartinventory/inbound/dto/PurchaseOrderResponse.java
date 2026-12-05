package com.thanhnh.smartinventory.inbound.dto;

import com.thanhnh.smartinventory.inbound.domain.PurchaseOrder;
import com.thanhnh.smartinventory.inbound.domain.PurchaseOrderStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderResponse(
        UUID id,
        UUID warehouseId,
        String poNumber,
        String supplierName,
        LocalDate expectedDate,
        PurchaseOrderStatus status,
        String note,
        List<PurchaseOrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
    public static PurchaseOrderResponse from(PurchaseOrder order) {
        return new PurchaseOrderResponse(
                order.getId(),
                order.getWarehouse().getId(),
                order.getPoNumber(),
                order.getSupplierName(),
                order.getExpectedDate(),
                order.getStatus(),
                order.getNote(),
                order.getItems().stream().map(PurchaseOrderItemResponse::from).toList(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    public static PurchaseOrderResponse summary(PurchaseOrder order) {
        return new PurchaseOrderResponse(
                order.getId(),
                order.getWarehouse().getId(),
                order.getPoNumber(),
                order.getSupplierName(),
                order.getExpectedDate(),
                order.getStatus(),
                order.getNote(),
                List.of(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
