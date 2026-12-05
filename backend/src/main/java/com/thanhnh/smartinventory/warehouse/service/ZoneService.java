package com.thanhnh.smartinventory.warehouse.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.DuplicateResourceException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.domain.Zone;
import com.thanhnh.smartinventory.warehouse.domain.ZoneStatus;
import com.thanhnh.smartinventory.warehouse.domain.ZoneType;
import com.thanhnh.smartinventory.warehouse.dto.ZoneRequest;
import com.thanhnh.smartinventory.warehouse.dto.ZoneResponse;
import com.thanhnh.smartinventory.warehouse.repository.ZoneRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ZoneService {

    private final ZoneRepository zoneRepository;
    private final WarehouseService warehouseService;
    private final WarehouseAccessGuard warehouseAccessGuard;

    public ZoneService(
            ZoneRepository zoneRepository,
            WarehouseService warehouseService,
            WarehouseAccessGuard warehouseAccessGuard
    ) {
        this.zoneRepository = zoneRepository;
        this.warehouseService = warehouseService;
        this.warehouseAccessGuard = warehouseAccessGuard;
    }

    @Transactional(readOnly = true)
    public PageResponse<ZoneResponse> search(UUID warehouseId, String keyword, ZoneType type, Pageable pageable) {
        warehouseAccessGuard.requireWarehouse(warehouseId);
        String q = (keyword == null || keyword.isBlank()) ? "" : keyword.trim();
        return PageResponse.of(zoneRepository.search(warehouseId, q, type, pageable).map(ZoneResponse::from));
    }

    @Transactional(readOnly = true)
    public ZoneResponse get(UUID warehouseId, UUID zoneId) {
        return ZoneResponse.from(getEntity(warehouseId, zoneId));
    }

    @Transactional
    public ZoneResponse create(UUID warehouseId, ZoneRequest request) {
        warehouseAccessGuard.requireWarehouse(warehouseId);
        Warehouse warehouse = warehouseService.getEntity(warehouseId);
        if (zoneRepository.existsByWarehouseIdAndCodeIgnoreCase(warehouseId, request.code().trim())) {
            throw new DuplicateResourceException("Zone code already exists in this warehouse");
        }
        Zone zone = new Zone();
        zone.setWarehouse(warehouse);
        apply(zone, request);
        return ZoneResponse.from(zoneRepository.save(zone));
    }

    @Transactional
    public ZoneResponse update(UUID warehouseId, UUID zoneId, ZoneRequest request) {
        Zone zone = getEntity(warehouseId, zoneId);
        if (!zone.getCode().equalsIgnoreCase(request.code().trim())
                && zoneRepository.existsByWarehouseIdAndCodeIgnoreCase(warehouseId, request.code().trim())) {
            throw new DuplicateResourceException("Zone code already exists in this warehouse");
        }
        apply(zone, request);
        return ZoneResponse.from(zone);
    }

    @Transactional
    public void delete(UUID warehouseId, UUID zoneId) {
        Zone zone = getEntity(warehouseId, zoneId);
        zone.markDeleted();
    }

    public Zone getEntity(UUID warehouseId, UUID zoneId) {
        warehouseAccessGuard.requireWarehouse(warehouseId);
        return zoneRepository.findByIdAndWarehouseId(zoneId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Zone not found"));
    }

    private void apply(Zone zone, ZoneRequest request) {
        zone.setCode(request.code().trim().toUpperCase());
        zone.setName(request.name().trim());
        zone.setType(request.type());
        zone.setStatus(request.status() == null ? ZoneStatus.ACTIVE : request.status());
    }
}
