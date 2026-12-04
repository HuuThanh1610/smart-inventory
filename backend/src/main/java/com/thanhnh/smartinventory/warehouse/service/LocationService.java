package com.thanhnh.smartinventory.warehouse.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.DuplicateResourceException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.warehouse.domain.Location;
import com.thanhnh.smartinventory.warehouse.domain.LocationStatus;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.domain.Zone;
import com.thanhnh.smartinventory.warehouse.dto.BulkLocationRequest;
import com.thanhnh.smartinventory.warehouse.dto.LocationRequest;
import com.thanhnh.smartinventory.warehouse.dto.LocationResponse;
import com.thanhnh.smartinventory.warehouse.repository.LocationRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class LocationService {

    private final LocationRepository locationRepository;
    private final WarehouseService warehouseService;
    private final ZoneService zoneService;
    private final WarehouseAccessGuard warehouseAccessGuard;

    public LocationService(
            LocationRepository locationRepository,
            WarehouseService warehouseService,
            ZoneService zoneService,
            WarehouseAccessGuard warehouseAccessGuard
    ) {
        this.locationRepository = locationRepository;
        this.warehouseService = warehouseService;
        this.zoneService = zoneService;
        this.warehouseAccessGuard = warehouseAccessGuard;
    }

    @Transactional(readOnly = true)
    public PageResponse<LocationResponse> search(
            UUID warehouseId,
            UUID zoneId,
            String keyword,
            LocationStatus status,
            Pageable pageable
    ) {
        warehouseAccessGuard.requireWarehouse(warehouseId);
        String q = (keyword == null || keyword.isBlank()) ? "" : keyword.trim();
        return PageResponse.of(
                locationRepository.search(warehouseId, zoneId, q, status, pageable).map(LocationResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public LocationResponse get(UUID warehouseId, UUID locationId) {
        return LocationResponse.from(getEntity(warehouseId, locationId));
    }

    @Transactional
    public LocationResponse create(UUID warehouseId, LocationRequest request) {
        warehouseAccessGuard.requireWarehouse(warehouseId);
        Warehouse warehouse = warehouseService.getEntity(warehouseId);
        Zone zone = zoneService.getEntity(warehouseId, request.zoneId());
        String code = request.code().trim().toUpperCase();
        if (locationRepository.existsByWarehouseIdAndCodeIgnoreCase(warehouseId, code)) {
            throw new DuplicateResourceException("Location code already exists in this warehouse");
        }
        Location location = new Location();
        location.setWarehouse(warehouse);
        location.setZone(zone);
        apply(location, request, code);
        return LocationResponse.from(locationRepository.save(location));
    }

    @Transactional
    public LocationResponse update(UUID warehouseId, UUID locationId, LocationRequest request) {
        Location location = getEntity(warehouseId, locationId);
        Zone zone = zoneService.getEntity(warehouseId, request.zoneId());
        String code = request.code().trim().toUpperCase();
        if (!location.getCode().equalsIgnoreCase(code)
                && locationRepository.existsByWarehouseIdAndCodeIgnoreCase(warehouseId, code)) {
            throw new DuplicateResourceException("Location code already exists in this warehouse");
        }
        location.setZone(zone);
        apply(location, request, code);
        return LocationResponse.from(location);
    }

    @Transactional
    public void delete(UUID warehouseId, UUID locationId) {
        Location location = getEntity(warehouseId, locationId);
        location.markDeleted();
    }

    @Transactional
    public List<LocationResponse> bulkCreate(UUID warehouseId, BulkLocationRequest request) {
        warehouseAccessGuard.requireWarehouse(warehouseId);
        Warehouse warehouse = warehouseService.getEntity(warehouseId);
        Zone zone = zoneService.getEntity(warehouseId, request.zoneId());
        List<Location> created = new ArrayList<>();
        for (int shelf = 1; shelf <= request.shelfCount(); shelf++) {
            for (int bin = 1; bin <= request.binCount(); bin++) {
                String code = formatCode(request.aisle(), request.rack(), shelf, bin);
                if (locationRepository.existsByWarehouseIdAndCodeIgnoreCase(warehouseId, code)) {
                    continue;
                }
                Location location = new Location();
                location.setWarehouse(warehouse);
                location.setZone(zone);
                location.setCode(code);
                location.setAisle(pad(request.aisle()));
                location.setRack(pad(request.rack()));
                location.setShelf(pad(String.valueOf(shelf)));
                location.setBin(pad(String.valueOf(bin)));
                location.setMaxCapacity(request.maxCapacity());
                location.setStatus(LocationStatus.AVAILABLE);
                created.add(location);
            }
        }
        return locationRepository.saveAll(created).stream().map(LocationResponse::from).toList();
    }

    private Location getEntity(UUID warehouseId, UUID locationId) {
        warehouseAccessGuard.requireWarehouse(warehouseId);
        return locationRepository.findByIdAndWarehouseId(locationId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found"));
    }

    private void apply(Location location, LocationRequest request, String code) {
        location.setCode(code);
        location.setAisle(request.aisle());
        location.setRack(request.rack());
        location.setShelf(request.shelf());
        location.setBin(request.bin());
        location.setMaxCapacity(request.maxCapacity());
        location.setStatus(request.status() == null ? LocationStatus.AVAILABLE : request.status());
    }

    private String formatCode(String aisle, String rack, int shelf, int bin) {
        return "A%s-R%s-S%s-B%s".formatted(pad(aisle), pad(rack), pad(String.valueOf(shelf)), pad(String.valueOf(bin)));
    }

    private String pad(String value) {
        String trimmed = value.trim();
        if (trimmed.matches("\\d+")) {
            return String.format("%02d", Integer.parseInt(trimmed));
        }
        return trimmed.toUpperCase();
    }
}
