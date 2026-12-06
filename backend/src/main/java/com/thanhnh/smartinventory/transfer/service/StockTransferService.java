package com.thanhnh.smartinventory.transfer.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.BadRequestException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.inbound.service.DocumentNumberService;
import com.thanhnh.smartinventory.inventory.domain.Batch;
import com.thanhnh.smartinventory.inventory.domain.MovementType;
import com.thanhnh.smartinventory.inventory.domain.ReferenceType;
import com.thanhnh.smartinventory.inventory.repository.BatchRepository;
import com.thanhnh.smartinventory.inventory.service.IdempotencyService;
import com.thanhnh.smartinventory.inventory.service.InventoryStockService;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.product.repository.ProductRepository;
import com.thanhnh.smartinventory.transfer.domain.StockTransfer;
import com.thanhnh.smartinventory.transfer.domain.StockTransferItem;
import com.thanhnh.smartinventory.transfer.domain.TransferStatus;
import com.thanhnh.smartinventory.transfer.domain.TransferType;
import com.thanhnh.smartinventory.transfer.dto.BinToBinTransferRequest;
import com.thanhnh.smartinventory.transfer.dto.ReceiveTransferItemRequest;
import com.thanhnh.smartinventory.transfer.dto.ReceiveTransferRequest;
import com.thanhnh.smartinventory.transfer.dto.StockTransferResponse;
import com.thanhnh.smartinventory.transfer.dto.WarehouseTransferItemRequest;
import com.thanhnh.smartinventory.transfer.dto.WarehouseTransferRequest;
import com.thanhnh.smartinventory.transfer.repository.StockTransferRepository;
import com.thanhnh.smartinventory.warehouse.domain.Location;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.repository.LocationRepository;
import com.thanhnh.smartinventory.warehouse.service.WarehouseService;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StockTransferService {

    private final StockTransferRepository stockTransferRepository;
    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final LocationRepository locationRepository;
    private final WarehouseService warehouseService;
    private final InventoryStockService inventoryStockService;
    private final WarehouseAccessGuard warehouseAccessGuard;
    private final DocumentNumberService documentNumberService;
    private final IdempotencyService idempotencyService;

    public StockTransferService(
            StockTransferRepository stockTransferRepository,
            ProductRepository productRepository,
            BatchRepository batchRepository,
            LocationRepository locationRepository,
            WarehouseService warehouseService,
            InventoryStockService inventoryStockService,
            WarehouseAccessGuard warehouseAccessGuard,
            DocumentNumberService documentNumberService,
            IdempotencyService idempotencyService
    ) {
        this.stockTransferRepository = stockTransferRepository;
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.locationRepository = locationRepository;
        this.warehouseService = warehouseService;
        this.inventoryStockService = inventoryStockService;
        this.warehouseAccessGuard = warehouseAccessGuard;
        this.documentNumberService = documentNumberService;
        this.idempotencyService = idempotencyService;
    }

    @Transactional(readOnly = true)
    public PageResponse<StockTransferResponse> search(
            TransferStatus status,
            TransferType transferType,
            String keyword,
            Pageable pageable
    ) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        return PageResponse.of(
                stockTransferRepository.searchVisible(
                        warehouseId,
                        status,
                        transferType,
                        blankToEmpty(keyword),
                        pageable
                ).map(StockTransferResponse::summary)
        );
    }

    @Transactional(readOnly = true)
    public StockTransferResponse get(UUID id) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        StockTransfer transfer = stockTransferRepository.findVisibleById(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer not found"));
        return StockTransferResponse.from(transfer);
    }

    @Transactional
    public StockTransferResponse binToBin(
            BinToBinTransferRequest request,
            String idempotencyKey,
            AuthenticatedUser user
    ) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        StockTransferResponse cached = cachedResponse(warehouseId, idempotencyKey);
        if (cached != null) {
            return cached;
        }
        if (request.fromLocationId().equals(request.toLocationId())) {
            throw new BadRequestException("Source and destination locations must be different");
        }

        Warehouse warehouse = warehouseService.getEntity(warehouseId);
        Location from = requireLocation(request.fromLocationId(), warehouseId, "Source location not found");
        Location to = requireLocation(request.toLocationId(), warehouseId, "Destination location not found");
        Product product = requireProduct(request.productId());
        Batch batch = requireBatch(request.batchId(), product);

        StockTransfer transfer = new StockTransfer();
        transfer.setTransferNumber(uniqueTransferNumber());
        transfer.setTransferType(TransferType.BIN_TO_BIN);
        transfer.setFromWarehouse(warehouse);
        transfer.setToWarehouse(warehouse);
        transfer.setStatus(TransferStatus.COMPLETED);
        transfer.setNote(request.note());
        transfer.setShippedBy(user.getUsername());
        transfer.setShippedAt(Instant.now());
        transfer.setReceivedBy(user.getUsername());
        transfer.setReceivedAt(Instant.now());

        StockTransferItem item = new StockTransferItem();
        item.setProduct(product);
        item.setBatch(batch);
        item.setFromLocation(from);
        item.setToLocation(to);
        item.setQuantity(request.quantity());
        transfer.addItem(item);

        StockTransfer saved = stockTransferRepository.save(transfer);
        moveWithinWarehouse(warehouse, from, to, product, batch, request.quantity(), saved.getId(), saved.getTransferNumber());

        StockTransferResponse response = StockTransferResponse.from(saved);
        idempotencyService.store(warehouseId, idempotencyKey, response);
        return response;
    }

    @Transactional
    public StockTransferResponse createWarehouseTransfer(WarehouseTransferRequest request) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        if (request.toWarehouseId().equals(warehouseId)) {
            throw new BadRequestException("Destination warehouse must be different from the current warehouse");
        }
        Warehouse fromWarehouse = warehouseService.getEntity(warehouseId);
        Warehouse toWarehouse = warehouseService.getEntity(request.toWarehouseId());

        StockTransfer transfer = new StockTransfer();
        transfer.setTransferNumber(uniqueTransferNumber());
        transfer.setTransferType(TransferType.WAREHOUSE_TO_WAREHOUSE);
        transfer.setFromWarehouse(fromWarehouse);
        transfer.setToWarehouse(toWarehouse);
        transfer.setStatus(TransferStatus.DRAFT);
        transfer.setNote(request.note());

        for (WarehouseTransferItemRequest line : request.items()) {
            Product product = requireProduct(line.productId());
            Batch batch = requireBatch(line.batchId(), product);
            Location from = requireLocation(line.fromLocationId(), warehouseId, "Source location not found");
            Location to = line.toLocationId() == null
                    ? null
                    : requireLocation(line.toLocationId(), request.toWarehouseId(), "Destination location not found");

            StockTransferItem item = new StockTransferItem();
            item.setProduct(product);
            item.setBatch(batch);
            item.setFromLocation(from);
            item.setToLocation(to);
            item.setQuantity(line.quantity());
            transfer.addItem(item);
        }

        return StockTransferResponse.from(stockTransferRepository.save(transfer));
    }

    @Transactional
    public StockTransferResponse ship(UUID id, String idempotencyKey, AuthenticatedUser user) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        StockTransferResponse cached = cachedResponse(warehouseId, idempotencyKey);
        if (cached != null) {
            return cached;
        }

        StockTransfer transfer = lockVisible(id, warehouseId);
        if (!transfer.getFromWarehouse().getId().equals(warehouseId)) {
            throw new AccessDeniedException("Only the source warehouse can ship this transfer");
        }
        if (transfer.getStatus() == TransferStatus.IN_TRANSIT || transfer.getStatus() == TransferStatus.COMPLETED) {
            StockTransferResponse already = StockTransferResponse.from(transfer);
            idempotencyService.store(warehouseId, idempotencyKey, already);
            return already;
        }
        requireTypeAndStatus(transfer, TransferType.WAREHOUSE_TO_WAREHOUSE, TransferStatus.DRAFT);

        for (StockTransferItem item : transfer.getItems()) {
            inventoryStockService.decrease(
                    transfer.getFromWarehouse(),
                    item.getFromLocation(),
                    item.getProduct(),
                    item.getBatch(),
                    item.getQuantity()
            );
            inventoryStockService.recordMovement(
                    transfer.getFromWarehouse(),
                    item.getProduct(),
                    item.getBatch(),
                    item.getFromLocation(),
                    null,
                    item.getQuantity(),
                    MovementType.TRANSFER,
                    ReferenceType.TRANSFER,
                    transfer.getId(),
                    "Ship " + transfer.getTransferNumber()
            );
        }

        transfer.setStatus(TransferStatus.IN_TRANSIT);
        transfer.setShippedBy(user.getUsername());
        transfer.setShippedAt(Instant.now());

        StockTransferResponse response = StockTransferResponse.from(transfer);
        idempotencyService.store(warehouseId, idempotencyKey, response);
        return response;
    }

    @Transactional
    public StockTransferResponse receive(
            UUID id,
            ReceiveTransferRequest request,
            String idempotencyKey,
            AuthenticatedUser user
    ) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        StockTransferResponse cached = cachedResponse(warehouseId, idempotencyKey);
        if (cached != null) {
            return cached;
        }

        StockTransfer transfer = lockVisible(id, warehouseId);
        if (!transfer.getToWarehouse().getId().equals(warehouseId)) {
            throw new AccessDeniedException("Only the destination warehouse can receive this transfer");
        }
        if (transfer.getStatus() == TransferStatus.COMPLETED) {
            StockTransferResponse already = StockTransferResponse.from(transfer);
            idempotencyService.store(warehouseId, idempotencyKey, already);
            return already;
        }
        requireTypeAndStatus(transfer, TransferType.WAREHOUSE_TO_WAREHOUSE, TransferStatus.IN_TRANSIT);

        Map<UUID, UUID> overrides = new HashMap<>();
        if (request != null && request.items() != null) {
            for (ReceiveTransferItemRequest line : request.items()) {
                overrides.put(line.itemId(), line.toLocationId());
            }
        }

        for (StockTransferItem item : transfer.getItems()) {
            UUID overrideId = overrides.get(item.getId());
            Location destination = overrideId != null
                    ? requireLocation(overrideId, warehouseId, "Destination location not found")
                    : item.getToLocation();
            if (destination == null) {
                throw new BadRequestException("A destination location is required for SKU " + item.getProduct().getSku());
            }
            if (!destination.getWarehouse().getId().equals(warehouseId)) {
                throw new BadRequestException("Destination location must belong to the receiving warehouse");
            }
            item.setToLocation(destination);

            inventoryStockService.increase(
                    transfer.getToWarehouse(),
                    destination,
                    item.getProduct(),
                    item.getBatch(),
                    item.getQuantity()
            );
            inventoryStockService.recordMovement(
                    transfer.getToWarehouse(),
                    item.getProduct(),
                    item.getBatch(),
                    null,
                    destination,
                    item.getQuantity(),
                    MovementType.TRANSFER,
                    ReferenceType.TRANSFER,
                    transfer.getId(),
                    "Receive " + transfer.getTransferNumber()
            );
        }

        transfer.setStatus(TransferStatus.COMPLETED);
        transfer.setReceivedBy(user.getUsername());
        transfer.setReceivedAt(Instant.now());

        StockTransferResponse response = StockTransferResponse.from(transfer);
        idempotencyService.store(warehouseId, idempotencyKey, response);
        return response;
    }

    @Transactional
    public StockTransferResponse cancel(UUID id) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        StockTransfer transfer = lockVisible(id, warehouseId);
        if (!transfer.getFromWarehouse().getId().equals(warehouseId)) {
            throw new AccessDeniedException("Only the source warehouse can cancel this transfer");
        }
        if (transfer.getStatus() != TransferStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT transfers can be cancelled");
        }
        transfer.setStatus(TransferStatus.CANCELLED);
        return StockTransferResponse.from(transfer);
    }

    private void moveWithinWarehouse(
            Warehouse warehouse,
            Location from,
            Location to,
            Product product,
            Batch batch,
            BigDecimal quantity,
            UUID transferId,
            String transferNumber
    ) {
        inventoryStockService.decrease(warehouse, from, product, batch, quantity);
        inventoryStockService.increase(warehouse, to, product, batch, quantity);
        inventoryStockService.recordMovement(
                warehouse,
                product,
                batch,
                from,
                to,
                quantity,
                MovementType.TRANSFER,
                ReferenceType.TRANSFER,
                transferId,
                "Bin-to-bin " + transferNumber
        );
    }

    private StockTransfer lockVisible(UUID id, UUID warehouseId) {
        return stockTransferRepository.lockVisibleById(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer not found"));
    }

    private void requireTypeAndStatus(StockTransfer transfer, TransferType type, TransferStatus status) {
        if (transfer.getTransferType() != type) {
            throw new BadRequestException("This action is only valid for " + type + " transfers");
        }
        if (transfer.getStatus() != status) {
            throw new BadRequestException("Transfer must be " + status);
        }
    }

    private Location requireLocation(UUID locationId, UUID warehouseId, String message) {
        return locationRepository.findByIdAndWarehouseId(locationId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException(message));
    }

    private Product requireProduct(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private Batch requireBatch(UUID batchId, Product product) {
        if (batchId == null) {
            return null;
        }
        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
        if (!batch.getProduct().getId().equals(product.getId())) {
            throw new BadRequestException("Batch does not belong to the selected product");
        }
        return batch;
    }

    private StockTransferResponse cachedResponse(UUID warehouseId, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        return idempotencyService.find(warehouseId, idempotencyKey, StockTransferResponse.class).orElse(null);
    }

    private String uniqueTransferNumber() {
        for (int i = 0; i < 8; i++) {
            String candidate = documentNumberService.nextTransferNumber();
            if (!stockTransferRepository.existsByTransferNumber(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to allocate a unique transfer number");
    }

    private String blankToEmpty(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}
