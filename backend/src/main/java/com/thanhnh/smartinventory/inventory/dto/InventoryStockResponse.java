package com.thanhnh.smartinventory.inventory.dto;

import com.thanhnh.smartinventory.inventory.domain.InventoryStock;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record InventoryStockResponse(
        UUID id,
        UUID warehouseId,
        UUID locationId,
        String locationCode,
        UUID zoneId,
        String zoneCode,
        UUID productId,
        String sku,
        String productName,
        UUID batchId,
        String batchNumber,
        LocalDate expiryDate,
        BigDecimal quantityOnHand,
        BigDecimal quantityAllocated,
        BigDecimal quantityAvailable,
        Instant updatedAt
) {
    public static InventoryStockResponse from(InventoryStock stock) {
        return new InventoryStockResponse(
                stock.getId(),
                stock.getWarehouse().getId(),
                stock.getLocation().getId(),
                stock.getLocation().getCode(),
                stock.getLocation().getZone().getId(),
                stock.getLocation().getZone().getCode(),
                stock.getProduct().getId(),
                stock.getProduct().getSku(),
                stock.getProduct().getName(),
                stock.getBatch() == null ? null : stock.getBatch().getId(),
                stock.getBatch() == null ? null : stock.getBatch().getBatchNumber(),
                stock.getBatch() == null ? null : stock.getBatch().getExpiryDate(),
                stock.getQuantityOnHand(),
                stock.getQuantityAllocated(),
                stock.getQuantityAvailable(),
                stock.getUpdatedAt()
        );
    }
}
