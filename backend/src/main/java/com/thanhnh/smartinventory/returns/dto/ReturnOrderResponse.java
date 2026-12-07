package com.thanhnh.smartinventory.returns.dto;

import com.thanhnh.smartinventory.returns.domain.ReturnReason;
import com.thanhnh.smartinventory.returns.domain.ReturnOrder;
import com.thanhnh.smartinventory.returns.domain.ReturnStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReturnOrderResponse(
        UUID id,
        UUID warehouseId,
        String rmaNumber,
        UUID salesOrderId,
        String soNumber,
        ReturnReason reason,
        UUID quarantineLocationId,
        String quarantineLocationCode,
        ReturnStatus status,
        String receivedBy,
        Instant receivedAt,
        String inspectedBy,
        Instant inspectedAt,
        String note,
        List<ReturnOrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
    public static ReturnOrderResponse from(ReturnOrder order) {
        return new ReturnOrderResponse(
                order.getId(),
                order.getWarehouse().getId(),
                order.getRmaNumber(),
                order.getSalesOrder() == null ? null : order.getSalesOrder().getId(),
                order.getSalesOrder() == null ? null : order.getSalesOrder().getSoNumber(),
                order.getReason(),
                order.getQuarantineLocation().getId(),
                order.getQuarantineLocation().getCode(),
                order.getStatus(),
                order.getReceivedBy(),
                order.getReceivedAt(),
                order.getInspectedBy(),
                order.getInspectedAt(),
                order.getNote(),
                order.getItems().stream().map(ReturnOrderItemResponse::from).toList(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    public static ReturnOrderResponse summary(ReturnOrder order) {
        return new ReturnOrderResponse(
                order.getId(),
                order.getWarehouse().getId(),
                order.getRmaNumber(),
                order.getSalesOrder() == null ? null : order.getSalesOrder().getId(),
                order.getSalesOrder() == null ? null : order.getSalesOrder().getSoNumber(),
                order.getReason(),
                order.getQuarantineLocation().getId(),
                order.getQuarantineLocation().getCode(),
                order.getStatus(),
                order.getReceivedBy(),
                order.getReceivedAt(),
                order.getInspectedBy(),
                order.getInspectedAt(),
                order.getNote(),
                List.of(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
