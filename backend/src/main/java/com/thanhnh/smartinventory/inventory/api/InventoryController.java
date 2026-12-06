package com.thanhnh.smartinventory.inventory.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.inventory.domain.MovementType;
import com.thanhnh.smartinventory.inventory.domain.ReferenceType;
import com.thanhnh.smartinventory.inventory.dto.InventoryAlertsResponse;
import com.thanhnh.smartinventory.inventory.dto.InventoryStockResponse;
import com.thanhnh.smartinventory.inventory.dto.InventorySummaryResponse;
import com.thanhnh.smartinventory.inventory.dto.StockMovementResponse;
import com.thanhnh.smartinventory.inventory.service.InventoryQueryService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryQueryService inventoryQueryService;

    public InventoryController(InventoryQueryService inventoryQueryService) {
        this.inventoryQueryService = inventoryQueryService;
    }

    @GetMapping("/stocks")
    public ApiResponse<PageResponse<InventoryStockResponse>> stocks(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UUID zoneId,
            @RequestParam(required = false) UUID locationId,
            @RequestParam(required = false) String batchNumber,
            @RequestParam(required = false) Boolean onlyAvailable,
            @PageableDefault(size = 20, sort = "updatedAt") Pageable pageable
    ) {
        return ApiResponse.ok(inventoryQueryService.searchStocks(
                keyword, zoneId, locationId, batchNumber, onlyAvailable, pageable));
    }

    @GetMapping("/summary")
    public ApiResponse<PageResponse<InventorySummaryResponse>> summary(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ApiResponse.ok(inventoryQueryService.summarize(keyword, pageable));
    }

    @GetMapping("/movements")
    public ApiResponse<PageResponse<StockMovementResponse>> movements(
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) MovementType movementType,
            @RequestParam(required = false) ReferenceType referenceType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ApiResponse.ok(inventoryQueryService.searchMovements(
                productId, movementType, referenceType, fromDate, toDate, pageable));
    }

    @GetMapping("/alerts")
    public ApiResponse<InventoryAlertsResponse> alerts(
            @RequestParam(required = false) Integer expiryDays
    ) {
        return ApiResponse.ok(inventoryQueryService.alerts(expiryDays));
    }
}
