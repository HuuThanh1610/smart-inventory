package com.thanhnh.smartinventory.inbound.service;

import com.thanhnh.smartinventory.inventory.domain.InventoryStock;
import com.thanhnh.smartinventory.inventory.repository.InventoryStockRepository;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.warehouse.domain.Location;
import com.thanhnh.smartinventory.warehouse.domain.LocationStatus;
import com.thanhnh.smartinventory.warehouse.domain.ZoneType;
import com.thanhnh.smartinventory.warehouse.repository.LocationRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class PutawayStrategy {

    private final LocationRepository locationRepository;
    private final InventoryStockRepository inventoryStockRepository;

    public PutawayStrategy(
            LocationRepository locationRepository,
            InventoryStockRepository inventoryStockRepository
    ) {
        this.locationRepository = locationRepository;
        this.inventoryStockRepository = inventoryStockRepository;
    }

    public Location suggest(UUID warehouseId, Product product, BigDecimal quantity) {
        List<Location> storage = locationRepository.findStorageAvailable(warehouseId, ZoneType.STORAGE, LocationStatus.AVAILABLE);
        if (storage.isEmpty()) {
            return null;
        }
        Map<UUID, BigDecimal> onHandByLocation = inventoryStockRepository
                .findOnHandByWarehouseAndProduct(warehouseId, product.getId())
                .stream()
                .collect(Collectors.groupingBy(
                        stock -> stock.getLocation().getId(),
                        Collectors.reducing(BigDecimal.ZERO, InventoryStock::getQuantityOnHand, BigDecimal::add)
                ));

        Location sameSku = storage.stream()
                .filter(location -> onHandByLocation.containsKey(location.getId()))
                .filter(location -> hasCapacity(location, onHandByLocation.get(location.getId()), quantity))
                .min(this::compareAddress)
                .orElse(null);
        if (sameSku != null) {
            return sameSku;
        }

        return storage.stream()
                .filter(location -> isEmpty(location.getId(), onHandByLocation)
                        && hasCapacity(location, BigDecimal.ZERO, quantity))
                .min(this::compareAddress)
                .orElse(storage.stream()
                        .filter(location -> hasCapacity(
                                location,
                                onHand(location.getId()),
                                quantity
                        ))
                        .min(this::compareAddress)
                        .orElse(storage.getFirst()));
    }

    private boolean isEmpty(UUID locationId, Map<UUID, BigDecimal> onHandByLocation) {
        return !onHandByLocation.containsKey(locationId) && onHand(locationId).compareTo(BigDecimal.ZERO) == 0;
    }

    private BigDecimal onHand(UUID locationId) {
        BigDecimal value = inventoryStockRepository.sumOnHandByLocation(locationId);
        return value == null ? BigDecimal.ZERO : value;
    }

    private boolean hasCapacity(Location location, BigDecimal currentOnHand, BigDecimal incoming) {
        if (location.getMaxCapacity() == null) {
            return true;
        }
        BigDecimal current = currentOnHand == null ? BigDecimal.ZERO : currentOnHand;
        return current.add(incoming).compareTo(location.getMaxCapacity()) <= 0;
    }

    private int compareAddress(Location a, Location b) {
        return Comparator.comparing(Location::getAisle, Comparator.nullsLast(String::compareTo))
                .thenComparing(Location::getRack, Comparator.nullsLast(String::compareTo))
                .thenComparing(Location::getShelf, Comparator.nullsLast(String::compareTo))
                .thenComparing(Location::getBin, Comparator.nullsLast(String::compareTo))
                .thenComparing(Location::getCode)
                .compare(a, b);
    }
}
