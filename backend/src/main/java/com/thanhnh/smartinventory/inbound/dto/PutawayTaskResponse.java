package com.thanhnh.smartinventory.inbound.dto;

import com.thanhnh.smartinventory.inbound.domain.PutawayTask;
import com.thanhnh.smartinventory.inbound.domain.PutawayTaskStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PutawayTaskResponse(
        UUID id,
        UUID warehouseId,
        UUID goodsReceiptId,
        String grnNumber,
        UUID productId,
        String sku,
        String productName,
        UUID batchId,
        String batchNumber,
        UUID fromLocationId,
        String fromLocationCode,
        UUID suggestedLocationId,
        String suggestedLocationCode,
        UUID actualLocationId,
        String actualLocationCode,
        BigDecimal quantity,
        PutawayTaskStatus status,
        String assignedTo,
        Instant completedAt,
        Instant createdAt
) {
    public static PutawayTaskResponse from(PutawayTask task) {
        return new PutawayTaskResponse(
                task.getId(),
                task.getWarehouse().getId(),
                task.getGoodsReceipt().getId(),
                task.getGoodsReceipt().getGrnNumber(),
                task.getProduct().getId(),
                task.getProduct().getSku(),
                task.getProduct().getName(),
                task.getBatch() == null ? null : task.getBatch().getId(),
                task.getBatch() == null ? null : task.getBatch().getBatchNumber(),
                task.getFromLocation().getId(),
                task.getFromLocation().getCode(),
                task.getSuggestedLocation() == null ? null : task.getSuggestedLocation().getId(),
                task.getSuggestedLocation() == null ? null : task.getSuggestedLocation().getCode(),
                task.getActualLocation() == null ? null : task.getActualLocation().getId(),
                task.getActualLocation() == null ? null : task.getActualLocation().getCode(),
                task.getQuantity(),
                task.getStatus(),
                task.getAssignedTo(),
                task.getCompletedAt(),
                task.getCreatedAt()
        );
    }
}
