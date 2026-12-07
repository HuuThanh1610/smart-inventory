package com.thanhnh.smartinventory.outbound.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.outbound.domain.SalesChannel;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus;
import com.thanhnh.smartinventory.outbound.dto.SalesOrderRequest;
import com.thanhnh.smartinventory.outbound.dto.SalesOrderResponse;
import com.thanhnh.smartinventory.outbound.service.SalesOrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sales-orders")
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    public SalesOrderController(SalesOrderService salesOrderService) {
        this.salesOrderService = salesOrderService;
    }

    @GetMapping
    public ApiResponse<PageResponse<SalesOrderResponse>> search(
            @RequestParam(required = false) SalesOrderStatus status,
            @RequestParam(required = false) SalesChannel channel,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ApiResponse.ok(salesOrderService.search(status, channel, keyword, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<SalesOrderResponse> get(@PathVariable UUID id) {
        return ApiResponse.ok(salesOrderService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<SalesOrderResponse> create(@Valid @RequestBody SalesOrderRequest request) {
        return ApiResponse.ok("Sales order created", salesOrderService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<SalesOrderResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody SalesOrderRequest request
    ) {
        return ApiResponse.ok("Sales order updated", salesOrderService.update(id, request));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<SalesOrderResponse> confirm(@PathVariable UUID id) {
        return ApiResponse.ok("Sales order allocated", salesOrderService.confirm(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<SalesOrderResponse> cancel(@PathVariable UUID id) {
        return ApiResponse.ok("Sales order cancelled", salesOrderService.cancel(id));
    }
}
