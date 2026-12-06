package com.thanhnh.smartinventory.transfer.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.transfer.domain.TransferStatus;
import com.thanhnh.smartinventory.transfer.domain.TransferType;
import com.thanhnh.smartinventory.transfer.dto.BinToBinTransferRequest;
import com.thanhnh.smartinventory.transfer.dto.ReceiveTransferRequest;
import com.thanhnh.smartinventory.transfer.dto.StockTransferResponse;
import com.thanhnh.smartinventory.transfer.dto.WarehouseTransferRequest;
import com.thanhnh.smartinventory.transfer.service.StockTransferService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transfers")
public class StockTransferController {

    private final StockTransferService stockTransferService;

    public StockTransferController(StockTransferService stockTransferService) {
        this.stockTransferService = stockTransferService;
    }

    @GetMapping
    public ApiResponse<PageResponse<StockTransferResponse>> search(
            @RequestParam(required = false) TransferStatus status,
            @RequestParam(required = false) TransferType transferType,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ApiResponse.ok(stockTransferService.search(status, transferType, keyword, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<StockTransferResponse> get(@PathVariable UUID id) {
        return ApiResponse.ok(stockTransferService.get(id));
    }

    @PostMapping("/bin-to-bin")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<StockTransferResponse> binToBin(
            @Valid @RequestBody BinToBinTransferRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok("Bin-to-bin transfer completed", stockTransferService.binToBin(request, idempotencyKey, user));
    }

    @PostMapping("/warehouse")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<StockTransferResponse> createWarehouse(
            @Valid @RequestBody WarehouseTransferRequest request
    ) {
        return ApiResponse.ok("Warehouse transfer drafted", stockTransferService.createWarehouseTransfer(request));
    }

    @PostMapping("/{id}/ship")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<StockTransferResponse> ship(
            @PathVariable UUID id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok("Transfer shipped", stockTransferService.ship(id, idempotencyKey, user));
    }

    @PostMapping("/{id}/receive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<StockTransferResponse> receive(
            @PathVariable UUID id,
            @RequestBody(required = false) ReceiveTransferRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        ReceiveTransferRequest body = request == null ? new ReceiveTransferRequest(null) : request;
        return ApiResponse.ok("Transfer received", stockTransferService.receive(id, body, idempotencyKey, user));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<StockTransferResponse> cancel(@PathVariable UUID id) {
        return ApiResponse.ok("Transfer cancelled", stockTransferService.cancel(id));
    }
}
