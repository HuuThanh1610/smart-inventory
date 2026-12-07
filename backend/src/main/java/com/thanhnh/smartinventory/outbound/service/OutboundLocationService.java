package com.thanhnh.smartinventory.outbound.service;

import com.thanhnh.smartinventory.common.exception.BadRequestException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.warehouse.domain.Location;
import com.thanhnh.smartinventory.warehouse.domain.LocationStatus;
import com.thanhnh.smartinventory.warehouse.domain.ZoneType;
import com.thanhnh.smartinventory.warehouse.repository.LocationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class OutboundLocationService {

    private final LocationRepository locationRepository;

    public OutboundLocationService(LocationRepository locationRepository) {
        this.locationRepository = locationRepository;
    }

    public Location defaultPackingLocation(UUID warehouseId) {
        List<Location> packing = locationRepository.findStorageAvailable(
                warehouseId,
                ZoneType.PACKING,
                LocationStatus.AVAILABLE
        );
        if (packing.isEmpty()) {
            throw new BadRequestException("Warehouse has no available PACKING location");
        }
        return packing.getFirst();
    }

    public Location requireLocation(UUID locationId, UUID warehouseId, String message) {
        return locationRepository.findByIdAndWarehouseId(locationId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException(message));
    }
}
