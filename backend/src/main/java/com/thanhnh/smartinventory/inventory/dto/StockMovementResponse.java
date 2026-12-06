package com.thanhnh.smartinventory.inventory.dto;

import com.thanhnh.smartinventory.inventory.domain.MovementType;
import com.thanhnh.smartinventory.inventory.domain.ReferenceType;
import com.thanhnh.smartinventory.inventory.domain.StockMovement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockMovementResponse(
        UUID id,
        UUID warehouseId,
        UUID productId,
        String sku,
        String productName,
        UUID batchId,
        String batchNumber,
        UUID fromLocationId,
        String fromLocationCode,
        UUID toLocationId,
        String toLocationCode,
        BigDecimal quantity,
        MovementType movementType,
        ReferenceType referenceType,
        UUID referenceId,
        String note,
        String createdBy,
        Instant createdAt
) {
    public static StockMovementResponse from(StockMovement movement) {
        return new StockMovementResponse(
                movement.getId(),
                movement.getWarehouse().getId(),
                movement.getProduct().getId(),
                movement.getProduct().getSku(),
                movement.getProduct().getName(),
                movement.getBatch() == null ? null : movement.getBatch().getId(),
                movement.getBatch() == null ? null : movement.getBatch().getBatchNumber(),
                movement.getFromLocation() == null ? null : movement.getFromLocation().getId(),
                movement.getFromLocation() == null ? null : movement.getFromLocation().getCode(),
                movement.getToLocation() == null ? null : movement.getToLocation().getId(),
                movement.getToLocation() == null ? null : movement.getToLocation().getCode(),
                movement.getQuantity(),
                movement.getMovementType(),
                movement.getReferenceType(),
                movement.getReferenceId(),
                movement.getNote(),
                movement.getCreatedBy(),
                movement.getCreatedAt()
        );
    }
}
