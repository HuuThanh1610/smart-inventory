package com.thanhnh.smartinventory.warehouse.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.warehouse.domain.WarehouseStatus;
import com.thanhnh.smartinventory.warehouse.dto.WarehouseRequest;
import com.thanhnh.smartinventory.warehouse.dto.WarehouseResponse;
import com.thanhnh.smartinventory.warehouse.service.WarehouseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/warehouses")
public class WarehouseController {

    private final WarehouseService warehouseService;

    public WarehouseController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @GetMapping
    public ApiResponse<PageResponse<WarehouseResponse>> search(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) WarehouseStatus status,
            @PageableDefault(size = 20, sort = "code") Pageable pageable
    ) {
        return ApiResponse.ok(warehouseService.search(user, keyword, status, pageable));
    }

    @GetMapping("/{warehouseId}")
    public ApiResponse<WarehouseResponse> get(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID warehouseId
    ) {
        return ApiResponse.ok(warehouseService.get(user, warehouseId));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<WarehouseResponse> create(@Valid @RequestBody WarehouseRequest request) {
        return ApiResponse.ok("Warehouse created", warehouseService.create(request));
    }

    @PutMapping("/{warehouseId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<WarehouseResponse> update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID warehouseId,
            @Valid @RequestBody WarehouseRequest request
    ) {
        warehouseService.assertWritableByManager(user);
        return ApiResponse.ok("Warehouse updated", warehouseService.update(warehouseId, request));
    }

    @DeleteMapping("/{warehouseId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<Void> delete(@PathVariable UUID warehouseId) {
        warehouseService.delete(warehouseId);
        return ApiResponse.okMessage("Warehouse deleted");
    }
}
