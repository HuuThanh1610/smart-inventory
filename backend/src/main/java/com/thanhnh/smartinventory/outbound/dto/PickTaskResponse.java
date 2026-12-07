package com.thanhnh.smartinventory.outbound.dto;

import com.thanhnh.smartinventory.outbound.domain.PickTask;
import com.thanhnh.smartinventory.outbound.domain.PickTaskStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PickTaskResponse(
        UUID id,
        UUID salesOrderItemId,
        UUID productId,
        String sku,
        String productName,
        UUID batchId,
        String batchNumber,
        LocalDate expiryDate,
        UUID fromLocationId,
        String fromLocationCode,
        String aisle,
        String rack,
        String shelf,
        String bin,
        UUID toLocationId,
        String toLocationCode,
        BigDecimal requiredQty,
        BigDecimal pickedQty,
        PickTaskStatus status
) {
    public static PickTaskResponse from(PickTask task) {
        return new PickTaskResponse(
                task.getId(),
                task.getSalesOrderItem().getId(),
                task.getProduct().getId(),
                task.getProduct().getSku(),
                task.getProduct().getName(),
                task.getBatch() == null ? null : task.getBatch().getId(),
                task.getBatch() == null ? null : task.getBatch().getBatchNumber(),
                task.getBatch() == null ? null : task.getBatch().getExpiryDate(),
                task.getFromLocation().getId(),
                task.getFromLocation().getCode(),
                task.getFromLocation().getAisle(),
                task.getFromLocation().getRack(),
                task.getFromLocation().getShelf(),
                task.getFromLocation().getBin(),
                task.getToLocation() == null ? null : task.getToLocation().getId(),
                task.getToLocation() == null ? null : task.getToLocation().getCode(),
                task.getRequiredQty(),
                task.getPickedQty(),
                task.getStatus()
        );
    }
}
