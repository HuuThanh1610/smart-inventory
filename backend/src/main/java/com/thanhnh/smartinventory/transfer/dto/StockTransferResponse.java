package com.thanhnh.smartinventory.transfer.dto;

import com.thanhnh.smartinventory.transfer.domain.StockTransfer;
import com.thanhnh.smartinventory.transfer.domain.TransferStatus;
import com.thanhnh.smartinventory.transfer.domain.TransferType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StockTransferResponse(
        UUID id,
        String transferNumber,
        TransferType transferType,
        UUID fromWarehouseId,
        String fromWarehouseCode,
        String fromWarehouseName,
        UUID toWarehouseId,
        String toWarehouseCode,
        String toWarehouseName,
        TransferStatus status,
        String note,
        String shippedBy,
        Instant shippedAt,
        String receivedBy,
        Instant receivedAt,
        List<StockTransferItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
    public static StockTransferResponse from(StockTransfer transfer) {
        return new StockTransferResponse(
                transfer.getId(),
                transfer.getTransferNumber(),
                transfer.getTransferType(),
                transfer.getFromWarehouse().getId(),
                transfer.getFromWarehouse().getCode(),
                transfer.getFromWarehouse().getName(),
                transfer.getToWarehouse().getId(),
                transfer.getToWarehouse().getCode(),
                transfer.getToWarehouse().getName(),
                transfer.getStatus(),
                transfer.getNote(),
                transfer.getShippedBy(),
                transfer.getShippedAt(),
                transfer.getReceivedBy(),
                transfer.getReceivedAt(),
                transfer.getItems().stream().map(StockTransferItemResponse::from).toList(),
                transfer.getCreatedAt(),
                transfer.getUpdatedAt()
        );
    }

    public static StockTransferResponse summary(StockTransfer transfer) {
        return new StockTransferResponse(
                transfer.getId(),
                transfer.getTransferNumber(),
                transfer.getTransferType(),
                transfer.getFromWarehouse().getId(),
                transfer.getFromWarehouse().getCode(),
                transfer.getFromWarehouse().getName(),
                transfer.getToWarehouse().getId(),
                transfer.getToWarehouse().getCode(),
                transfer.getToWarehouse().getName(),
                transfer.getStatus(),
                transfer.getNote(),
                transfer.getShippedBy(),
                transfer.getShippedAt(),
                transfer.getReceivedBy(),
                transfer.getReceivedAt(),
                List.of(),
                transfer.getCreatedAt(),
                transfer.getUpdatedAt()
        );
    }
}
