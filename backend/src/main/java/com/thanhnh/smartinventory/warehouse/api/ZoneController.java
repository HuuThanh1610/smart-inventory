package com.thanhnh.smartinventory.warehouse.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.warehouse.domain.ZoneType;
import com.thanhnh.smartinventory.warehouse.dto.ZoneRequest;
import com.thanhnh.smartinventory.warehouse.dto.ZoneResponse;
import com.thanhnh.smartinventory.warehouse.service.WarehouseService;
import com.thanhnh.smartinventory.warehouse.service.ZoneService;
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
@RequestMapping("/api/v1/warehouses/{warehouseId}/zones")
public class ZoneController {

    private final ZoneService zoneService;
    private final WarehouseService warehouseService;

    public ZoneController(ZoneService zoneService, WarehouseService warehouseService) {
        this.zoneService = zoneService;
        this.warehouseService = warehouseService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ZoneResponse>> search(
            @PathVariable UUID warehouseId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ZoneType type,
            @PageableDefault(size = 50, sort = "code") Pageable pageable
    ) {
        return ApiResponse.ok(zoneService.search(warehouseId, keyword, type, pageable));
    }

    @GetMapping("/{zoneId}")
    public ApiResponse<ZoneResponse> get(@PathVariable UUID warehouseId, @PathVariable UUID zoneId) {
        return ApiResponse.ok(zoneService.get(warehouseId, zoneId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<ZoneResponse> create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID warehouseId,
            @Valid @RequestBody ZoneRequest request
    ) {
        warehouseService.assertWritableByManager(user);
        return ApiResponse.ok("Zone created", zoneService.create(warehouseId, request));
    }

    @PutMapping("/{zoneId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<ZoneResponse> update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID warehouseId,
            @PathVariable UUID zoneId,
            @Valid @RequestBody ZoneRequest request
    ) {
        warehouseService.assertWritableByManager(user);
        return ApiResponse.ok("Zone updated", zoneService.update(warehouseId, zoneId, request));
    }

    @DeleteMapping("/{zoneId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID warehouseId,
            @PathVariable UUID zoneId
    ) {
        warehouseService.assertWritableByManager(user);
        zoneService.delete(warehouseId, zoneId);
        return ApiResponse.okMessage("Zone deleted");
    }
}
