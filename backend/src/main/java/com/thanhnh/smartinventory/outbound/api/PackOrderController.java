package com.thanhnh.smartinventory.outbound.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.outbound.domain.PackOrderStatus;
import com.thanhnh.smartinventory.outbound.dto.PackOrderResponse;
import com.thanhnh.smartinventory.outbound.dto.ScanPackRequest;
import com.thanhnh.smartinventory.outbound.dto.StartPackRequest;
import com.thanhnh.smartinventory.outbound.service.PackOrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/pack-orders")
public class PackOrderController {

    private final PackOrderService packOrderService;

    public PackOrderController(PackOrderService packOrderService) {
        this.packOrderService = packOrderService;
    }

    @GetMapping
    public ApiResponse<PageResponse<PackOrderResponse>> search(
            @RequestParam(required = false) PackOrderStatus status,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ApiResponse.ok(packOrderService.search(status, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<PackOrderResponse> get(@PathVariable UUID id) {
        return ApiResponse.ok(packOrderService.get(id));
    }

    @PostMapping("/start")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<PackOrderResponse> start(@Valid @RequestBody StartPackRequest request) {
        return ApiResponse.ok("Packing started", packOrderService.start(request));
    }

    @PostMapping("/{id}/scan")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<PackOrderResponse> scan(
            @PathVariable UUID id,
            @Valid @RequestBody ScanPackRequest request
    ) {
        return ApiResponse.ok("Scan recorded", packOrderService.scan(id, request));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<PackOrderResponse> complete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok("Pack order completed", packOrderService.complete(id, user));
    }
}
