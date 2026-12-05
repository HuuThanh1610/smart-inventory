package com.thanhnh.smartinventory.warehouse.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.DuplicateResourceException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.auth.domain.UserRole;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.domain.WarehouseStatus;
import com.thanhnh.smartinventory.warehouse.dto.WarehouseRequest;
import com.thanhnh.smartinventory.warehouse.dto.WarehouseResponse;
import com.thanhnh.smartinventory.warehouse.repository.WarehouseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final WarehouseAccessGuard warehouseAccessGuard;

    public WarehouseService(WarehouseRepository warehouseRepository, WarehouseAccessGuard warehouseAccessGuard) {
        this.warehouseRepository = warehouseRepository;
        this.warehouseAccessGuard = warehouseAccessGuard;
    }

    @Transactional(readOnly = true)
    public PageResponse<WarehouseResponse> search(
            AuthenticatedUser user,
            String keyword,
            WarehouseStatus status,
            Pageable pageable
    ) {
        String q = blankToEmpty(keyword);
        Page<Warehouse> page;
        if (user.getRole() == UserRole.SUPER_ADMIN) {
            page = warehouseRepository.search(q, status, pageable);
        } else {
            Set<UUID> ids = user.getWarehouseIds();
            if (ids.isEmpty()) {
                return new PageResponse<>(java.util.List.of(), pageable.getPageNumber(), pageable.getPageSize(), 0, 0);
            }
            page = warehouseRepository.searchByIds(ids, q, status, pageable);
        }
        return PageResponse.of(page.map(WarehouseResponse::from));
    }

    @Transactional(readOnly = true)
    public WarehouseResponse get(AuthenticatedUser user, UUID id) {
        warehouseAccessGuard.requireWarehouse(id);
        return WarehouseResponse.from(getEntity(id));
    }

    @Transactional
    public WarehouseResponse create(WarehouseRequest request) {
        if (warehouseRepository.existsByCodeIgnoreCase(request.code().trim())) {
            throw new DuplicateResourceException("Warehouse code already exists");
        }
        Warehouse warehouse = new Warehouse();
        apply(warehouse, request);
        return WarehouseResponse.from(warehouseRepository.save(warehouse));
    }

    @Transactional
    public WarehouseResponse update(UUID id, WarehouseRequest request) {
        warehouseAccessGuard.requireWarehouse(id);
        Warehouse warehouse = getEntity(id);
        warehouseRepository.findByCodeIgnoreCase(request.code().trim())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Warehouse code already exists");
                });
        apply(warehouse, request);
        return WarehouseResponse.from(warehouse);
    }

    @Transactional
    public void delete(UUID id) {
        Warehouse warehouse = getEntity(id);
        warehouse.markDeleted();
    }

    public Warehouse getEntity(UUID id) {
        return warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found"));
    }

    public void assertWritableByManager(AuthenticatedUser user) {
        if (user.getRole() == UserRole.WAREHOUSE_STAFF) {
            throw new AccessDeniedException("Staff cannot modify warehouse master data");
        }
    }

    private void apply(Warehouse warehouse, WarehouseRequest request) {
        warehouse.setCode(request.code().trim().toUpperCase());
        warehouse.setName(request.name().trim());
        warehouse.setAddress(request.address());
        warehouse.setStatus(request.status() == null ? WarehouseStatus.ACTIVE : request.status());
    }

    private String blankToEmpty(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim();
    }
}
