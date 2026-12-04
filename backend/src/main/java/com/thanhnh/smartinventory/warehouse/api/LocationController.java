package com.thanhnh.smartinventory.warehouse.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.warehouse.domain.LocationStatus;
import com.thanhnh.smartinventory.warehouse.dto.BulkLocationRequest;
import com.thanhnh.smartinventory.warehouse.dto.LocationRequest;
import com.thanhnh.smartinventory.warehouse.dto.LocationResponse;
import com.thanhnh.smartinventory.warehouse.service.LocationService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/warehouses/{warehouseId}/locations")
public class LocationController {

    private final LocationService locationService;
    private final WarehouseService warehouseService;

    public LocationController(LocationService locationService, WarehouseService warehouseService) {
        this.locationService = locationService;
        this.warehouseService = warehouseService;
    }

    @GetMapping
    public ApiResponse<PageResponse<LocationResponse>> search(
            @PathVariable UUID warehouseId,
            @RequestParam(required = false) UUID zoneId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) LocationStatus status,
            @PageableDefault(size = 50, sort = "code") Pageable pageable
    ) {
        return ApiResponse.ok(locationService.search(warehouseId, zoneId, keyword, status, pageable));
    }

    @GetMapping("/{locationId}")
    public ApiResponse<LocationResponse> get(@PathVariable UUID warehouseId, @PathVariable UUID locationId) {
        return ApiResponse.ok(locationService.get(warehouseId, locationId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<LocationResponse> create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID warehouseId,
            @Valid @RequestBody LocationRequest request
    ) {
        warehouseService.assertWritableByManager(user);
        return ApiResponse.ok("Location created", locationService.create(warehouseId, request));
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<List<LocationResponse>> bulkCreate(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID warehouseId,
            @Valid @RequestBody BulkLocationRequest request
    ) {
        warehouseService.assertWritableByManager(user);
        List<LocationResponse> created = locationService.bulkCreate(warehouseId, request);
        return ApiResponse.ok("Created " + created.size() + " locations", created);
    }

    @PutMapping("/{locationId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<LocationResponse> update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID warehouseId,
            @PathVariable UUID locationId,
            @Valid @RequestBody LocationRequest request
    ) {
        warehouseService.assertWritableByManager(user);
        return ApiResponse.ok("Location updated", locationService.update(warehouseId, locationId, request));
    }

    @DeleteMapping("/{locationId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID warehouseId,
            @PathVariable UUID locationId
    ) {
        warehouseService.assertWritableByManager(user);
        locationService.delete(warehouseId, locationId);
        return ApiResponse.okMessage("Location deleted");
    }
}
