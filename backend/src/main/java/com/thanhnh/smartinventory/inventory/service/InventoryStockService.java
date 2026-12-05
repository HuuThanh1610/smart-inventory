package com.thanhnh.smartinventory.inventory.service;

import com.thanhnh.smartinventory.common.exception.BadRequestException;
import com.thanhnh.smartinventory.inventory.domain.Batch;
import com.thanhnh.smartinventory.inventory.domain.InventoryStock;
import com.thanhnh.smartinventory.inventory.domain.MovementType;
import com.thanhnh.smartinventory.inventory.domain.ReferenceType;
import com.thanhnh.smartinventory.inventory.domain.StockMovement;
import com.thanhnh.smartinventory.inventory.repository.InventoryStockRepository;
import com.thanhnh.smartinventory.inventory.repository.StockMovementRepository;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.warehouse.domain.Location;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
public class InventoryStockService {

    private final InventoryStockRepository inventoryStockRepository;
    private final StockMovementRepository stockMovementRepository;

    public InventoryStockService(
            InventoryStockRepository inventoryStockRepository,
            StockMovementRepository stockMovementRepository
    ) {
        this.inventoryStockRepository = inventoryStockRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    public InventoryStock increase(
            Warehouse warehouse,
            Location location,
            Product product,
            Batch batch,
            BigDecimal quantity
    ) {
        InventoryStock stock = lockOrCreate(warehouse, location, product, batch);
        stock.setQuantityOnHand(stock.getQuantityOnHand().add(quantity));
        stock.setQuantityAvailable(stock.getQuantityAvailable().add(quantity));
        return inventoryStockRepository.save(stock);
    }

    public InventoryStock decrease(
            Warehouse warehouse,
            Location location,
            Product product,
            Batch batch,
            BigDecimal quantity
    ) {
        InventoryStock stock = lockOrCreate(warehouse, location, product, batch);
        if (stock.getQuantityOnHand().compareTo(quantity) < 0
                || stock.getQuantityAvailable().compareTo(quantity) < 0) {
            throw new BadRequestException("Insufficient stock at location " + location.getCode());
        }
        stock.setQuantityOnHand(stock.getQuantityOnHand().subtract(quantity));
        stock.setQuantityAvailable(stock.getQuantityAvailable().subtract(quantity));
        return inventoryStockRepository.save(stock);
    }

    public void recordMovement(
            Warehouse warehouse,
            Product product,
            Batch batch,
            Location from,
            Location to,
            BigDecimal quantity,
            MovementType type,
            ReferenceType referenceType,
            UUID referenceId,
            String note
    ) {
        StockMovement movement = new StockMovement();
        movement.setWarehouse(warehouse);
        movement.setProduct(product);
        movement.setBatch(batch);
        movement.setFromLocation(from);
        movement.setToLocation(to);
        movement.setQuantity(quantity);
        movement.setMovementType(type);
        movement.setReferenceType(referenceType);
        movement.setReferenceId(referenceId);
        movement.setNote(note);
        stockMovementRepository.save(movement);
    }

    public BigDecimal onHandAt(UUID locationId) {
        return Optional.ofNullable(inventoryStockRepository.sumOnHandByLocation(locationId)).orElse(BigDecimal.ZERO);
    }

    private InventoryStock lockOrCreate(Warehouse warehouse, Location location, Product product, Batch batch) {
        Optional<InventoryStock> existing = batch == null
                ? inventoryStockRepository.lockWithoutBatch(warehouse.getId(), location.getId(), product.getId())
                : inventoryStockRepository.lockByBatch(warehouse.getId(), location.getId(), product.getId(), batch.getId());
        if (existing.isPresent()) {
            return existing.get();
        }
        InventoryStock created = new InventoryStock();
        created.setWarehouse(warehouse);
        created.setLocation(location);
        created.setProduct(product);
        created.setBatch(batch);
        created.setQuantityOnHand(BigDecimal.ZERO);
        created.setQuantityAllocated(BigDecimal.ZERO);
        created.setQuantityAvailable(BigDecimal.ZERO);
        try {
            return inventoryStockRepository.saveAndFlush(created);
        } catch (DataIntegrityViolationException ex) {
            return (batch == null
                    ? inventoryStockRepository.lockWithoutBatch(warehouse.getId(), location.getId(), product.getId())
                    : inventoryStockRepository.lockByBatch(
                    warehouse.getId(), location.getId(), product.getId(), batch.getId()))
                    .orElseThrow(() -> ex);
        }
    }
}
