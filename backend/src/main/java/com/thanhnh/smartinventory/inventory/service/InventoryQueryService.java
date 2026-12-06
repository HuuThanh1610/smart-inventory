package com.thanhnh.smartinventory.inventory.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.inventory.domain.MovementType;
import com.thanhnh.smartinventory.inventory.domain.ReferenceType;
import com.thanhnh.smartinventory.inventory.dto.ExpiringBatchResponse;
import com.thanhnh.smartinventory.inventory.dto.InventoryAlertsResponse;
import com.thanhnh.smartinventory.inventory.dto.InventoryStockResponse;
import com.thanhnh.smartinventory.inventory.dto.InventorySummaryResponse;
import com.thanhnh.smartinventory.inventory.dto.LowStockItemResponse;
import com.thanhnh.smartinventory.inventory.dto.StockMovementResponse;
import com.thanhnh.smartinventory.inventory.repository.InventoryStockRepository;
import com.thanhnh.smartinventory.inventory.repository.StockMovementRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class InventoryQueryService {

    private final InventoryStockRepository inventoryStockRepository;
    private final StockMovementRepository stockMovementRepository;
    private final WarehouseAccessGuard warehouseAccessGuard;

    public InventoryQueryService(
            InventoryStockRepository inventoryStockRepository,
            StockMovementRepository stockMovementRepository,
            WarehouseAccessGuard warehouseAccessGuard
    ) {
        this.inventoryStockRepository = inventoryStockRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.warehouseAccessGuard = warehouseAccessGuard;
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryStockResponse> searchStocks(
            String keyword,
            UUID zoneId,
            UUID locationId,
            String batchNumber,
            Boolean onlyAvailable,
            Pageable pageable
    ) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        boolean hideEmpty = onlyAvailable == null || onlyAvailable;
        return PageResponse.of(
                inventoryStockRepository.searchStocks(
                        warehouseId,
                        blankToEmpty(keyword),
                        zoneId,
                        locationId,
                        blankToEmpty(batchNumber),
                        hideEmpty,
                        pageable
                ).map(InventoryStockResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<InventorySummaryResponse> summarize(String keyword, Pageable pageable) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        return PageResponse.of(
                inventoryStockRepository.summarizeByProduct(warehouseId, blankToEmpty(keyword), pageable)
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<StockMovementResponse> searchMovements(
            UUID productId,
            MovementType movementType,
            ReferenceType referenceType,
            Instant fromDate,
            Instant toDate,
            Pageable pageable
    ) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        Instant from = fromDate == null ? Instant.EPOCH : fromDate;
        Instant to = toDate == null ? Instant.parse("9999-12-31T23:59:59Z") : toDate;
        return PageResponse.of(
                stockMovementRepository.search(
                        warehouseId,
                        productId,
                        movementType,
                        referenceType,
                        from,
                        to,
                        pageable
                ).map(StockMovementResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public InventoryAlertsResponse alerts(Integer expiryDays) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        int days = expiryDays == null ? 30 : expiryDays;
        if (days < 0) {
            days = 0;
        }
        List<LowStockItemResponse> lowStock = inventoryStockRepository.findLowStockItems(warehouseId);
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(days);
        List<ExpiringBatchResponse> expiring = inventoryStockRepository.findExpiringBatchRows(warehouseId, cutoff)
                .stream()
                .map(row -> {
                    LocalDate expiryDate = (LocalDate) row[5];
                    return new ExpiringBatchResponse(
                            (UUID) row[0],
                            (String) row[1],
                            (UUID) row[2],
                            (String) row[3],
                            (String) row[4],
                            expiryDate,
                            ChronoUnit.DAYS.between(today, expiryDate),
                            (BigDecimal) row[6]
                    );
                })
                .toList();
        return new InventoryAlertsResponse(lowStock, expiring);
    }

    private String blankToEmpty(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}
