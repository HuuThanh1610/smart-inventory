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

    public InventoryStock allocate(
            Warehouse warehouse,
            Location location,
            Product product,
            Batch batch,
            BigDecimal quantity
    ) {
        InventoryStock stock = lockOrCreate(warehouse, location, product, batch);
        if (stock.getQuantityAvailable().compareTo(quantity) < 0) {
            throw new BadRequestException("Insufficient available stock for SKU " + product.getSku());
        }
        stock.setQuantityAvailable(stock.getQuantityAvailable().subtract(quantity));
        stock.setQuantityAllocated(stock.getQuantityAllocated().add(quantity));
        return inventoryStockRepository.save(stock);
    }

    public InventoryStock releaseAllocation(
            Warehouse warehouse,
            Location location,
            Product product,
            Batch batch,
            BigDecimal quantity
    ) {
        InventoryStock stock = lockOrCreate(warehouse, location, product, batch);
        if (stock.getQuantityAllocated().compareTo(quantity) < 0) {
            throw new BadRequestException("Insufficient allocated stock for SKU " + product.getSku());
        }
        stock.setQuantityAllocated(stock.getQuantityAllocated().subtract(quantity));
        stock.setQuantityAvailable(stock.getQuantityAvailable().add(quantity));
        return inventoryStockRepository.save(stock);
    }

    public void moveAllocated(
            Warehouse warehouse,
            Location from,
            Location to,
            Product product,
            Batch batch,
            BigDecimal quantity
    ) {
        InventoryStock source = lockOrCreate(warehouse, from, product, batch);
        if (source.getQuantityOnHand().compareTo(quantity) < 0
                || source.getQuantityAllocated().compareTo(quantity) < 0) {
            throw new BadRequestException("Insufficient allocated stock at location " + from.getCode());
        }
        source.setQuantityOnHand(source.getQuantityOnHand().subtract(quantity));
        source.setQuantityAllocated(source.getQuantityAllocated().subtract(quantity));
        inventoryStockRepository.save(source);

        InventoryStock destination = lockOrCreate(warehouse, to, product, batch);
        destination.setQuantityOnHand(destination.getQuantityOnHand().add(quantity));
        destination.setQuantityAllocated(destination.getQuantityAllocated().add(quantity));
        inventoryStockRepository.save(destination);
    }

    public InventoryStock shipAllocated(
            Warehouse warehouse,
            Location location,
            Product product,
            Batch batch,
            BigDecimal quantity
    ) {
        InventoryStock stock = lockOrCreate(warehouse, location, product, batch);
        if (stock.getQuantityOnHand().compareTo(quantity) < 0
                || stock.getQuantityAllocated().compareTo(quantity) < 0) {
            throw new BadRequestException("Insufficient allocated stock at location " + location.getCode());
        }
        stock.setQuantityOnHand(stock.getQuantityOnHand().subtract(quantity));
        stock.setQuantityAllocated(stock.getQuantityAllocated().subtract(quantity));
        return inventoryStockRepository.save(stock);
    }

    public InventoryStock adjust(
            Warehouse warehouse,
            Location location,
            Product product,
            Batch batch,
            BigDecimal delta
    ) {
        if (delta.compareTo(BigDecimal.ZERO) == 0) {
            return lockOrCreate(warehouse, location, product, batch);
        }
        InventoryStock stock = lockOrCreate(warehouse, location, product, batch);
        BigDecimal nextOnHand = stock.getQuantityOnHand().add(delta);
        BigDecimal nextAvailable = stock.getQuantityAvailable().add(delta);
        if (nextOnHand.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Adjustment would make on-hand negative at " + location.getCode());
        }
        if (nextAvailable.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Adjustment would make available stock negative at " + location.getCode());
        }
        if (nextOnHand.compareTo(stock.getQuantityAllocated()) < 0) {
            throw new BadRequestException("Adjustment would make on-hand less than allocated at " + location.getCode());
        }
        stock.setQuantityOnHand(nextOnHand);
        stock.setQuantityAvailable(nextAvailable);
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
