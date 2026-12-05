package com.thanhnh.smartinventory.inbound.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.BadRequestException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.inbound.domain.GoodsReceipt;
import com.thanhnh.smartinventory.inbound.domain.GoodsReceiptItem;
import com.thanhnh.smartinventory.inbound.domain.GoodsReceiptStatus;
import com.thanhnh.smartinventory.inbound.domain.PurchaseOrder;
import com.thanhnh.smartinventory.inbound.domain.PurchaseOrderItem;
import com.thanhnh.smartinventory.inbound.domain.PurchaseOrderStatus;
import com.thanhnh.smartinventory.inbound.domain.PutawayTask;
import com.thanhnh.smartinventory.inbound.domain.PutawayTaskStatus;
import com.thanhnh.smartinventory.inbound.dto.GoodsReceiptRequest;
import com.thanhnh.smartinventory.inbound.dto.GoodsReceiptResponse;
import com.thanhnh.smartinventory.inbound.dto.ReceiveItemRequest;
import com.thanhnh.smartinventory.inbound.repository.GoodsReceiptRepository;
import com.thanhnh.smartinventory.inbound.repository.PutawayTaskRepository;
import com.thanhnh.smartinventory.inventory.domain.Batch;
import com.thanhnh.smartinventory.inventory.domain.MovementType;
import com.thanhnh.smartinventory.inventory.domain.ReferenceType;
import com.thanhnh.smartinventory.inventory.repository.BatchRepository;
import com.thanhnh.smartinventory.inventory.service.IdempotencyService;
import com.thanhnh.smartinventory.inventory.service.InventoryStockService;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.product.domain.TrackingType;
import com.thanhnh.smartinventory.warehouse.domain.Location;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.domain.ZoneType;
import com.thanhnh.smartinventory.warehouse.repository.LocationRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class GoodsReceiptService {

    private final GoodsReceiptRepository goodsReceiptRepository;
    private final PurchaseOrderService purchaseOrderService;
    private final LocationRepository locationRepository;
    private final BatchRepository batchRepository;
    private final PutawayTaskRepository putawayTaskRepository;
    private final PutawayStrategy putawayStrategy;
    private final InventoryStockService inventoryStockService;
    private final WarehouseAccessGuard warehouseAccessGuard;
    private final DocumentNumberService documentNumberService;
    private final IdempotencyService idempotencyService;

    public GoodsReceiptService(
            GoodsReceiptRepository goodsReceiptRepository,
            PurchaseOrderService purchaseOrderService,
            LocationRepository locationRepository,
            BatchRepository batchRepository,
            PutawayTaskRepository putawayTaskRepository,
            PutawayStrategy putawayStrategy,
            InventoryStockService inventoryStockService,
            WarehouseAccessGuard warehouseAccessGuard,
            DocumentNumberService documentNumberService,
            IdempotencyService idempotencyService
    ) {
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.purchaseOrderService = purchaseOrderService;
        this.locationRepository = locationRepository;
        this.batchRepository = batchRepository;
        this.putawayTaskRepository = putawayTaskRepository;
        this.putawayStrategy = putawayStrategy;
        this.inventoryStockService = inventoryStockService;
        this.warehouseAccessGuard = warehouseAccessGuard;
        this.documentNumberService = documentNumberService;
        this.idempotencyService = idempotencyService;
    }

    @Transactional(readOnly = true)
    public PageResponse<GoodsReceiptResponse> search(String keyword, Pageable pageable) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        String q = keyword == null || keyword.isBlank() ? "" : keyword.trim();
        return PageResponse.of(
                goodsReceiptRepository.search(warehouseId, q, pageable).map(GoodsReceiptResponse::summary)
        );
    }

    @Transactional(readOnly = true)
    public GoodsReceiptResponse get(UUID id) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        GoodsReceipt receipt = goodsReceiptRepository.findByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Goods receipt not found"));
        return GoodsReceiptResponse.from(receipt);
    }

    @Transactional
    public GoodsReceiptResponse receive(GoodsReceiptRequest request, String idempotencyKey, AuthenticatedUser user) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            var cached = idempotencyService.find(warehouseId, idempotencyKey, GoodsReceiptResponse.class);
            if (cached.isPresent()) {
                return cached.get();
            }
        }

        PurchaseOrder order = purchaseOrderService.getEntity(request.purchaseOrderId());
        if (order.getStatus() != PurchaseOrderStatus.CONFIRMED
                && order.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new BadRequestException("Purchase order must be CONFIRMED or PARTIALLY_RECEIVED");
        }

        Location receivingLocation = locationRepository
                .findByIdAndWarehouseId(request.receivingLocationId(), warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Receiving location not found"));
        if (receivingLocation.getZone().getType() != ZoneType.RECEIVING) {
            throw new BadRequestException("Receiving location must belong to a RECEIVING zone");
        }

        Warehouse warehouse = order.getWarehouse();
        GoodsReceipt receipt = new GoodsReceipt();
        receipt.setWarehouse(warehouse);
        receipt.setPurchaseOrder(order);
        receipt.setGrnNumber(uniqueGrnNumber());
        receipt.setReceivingLocation(receivingLocation);
        receipt.setReceivedBy(user.getUsername());
        receipt.setReceivedAt(Instant.now());
        receipt.setStatus(GoodsReceiptStatus.COMPLETED);
        receipt.setNote(request.note());

        Map<UUID, PurchaseOrderItem> itemsById = new HashMap<>();
        order.getItems().forEach(item -> itemsById.put(item.getId(), item));

        for (ReceiveItemRequest line : request.items()) {
            PurchaseOrderItem poItem = itemsById.get(line.purchaseOrderItemId());
            if (poItem == null) {
                throw new BadRequestException("Purchase order item does not belong to this PO");
            }
            if (line.receivedQty().compareTo(poItem.remainingQty()) > 0) {
                throw new BadRequestException("Received quantity exceeds remaining quantity for SKU "
                        + poItem.getProduct().getSku());
            }
            Product product = poItem.getProduct();
            Batch batch = resolveBatch(product, line);

            GoodsReceiptItem grnItem = new GoodsReceiptItem();
            grnItem.setPurchaseOrderItem(poItem);
            grnItem.setProduct(product);
            grnItem.setBatch(batch);
            grnItem.setReceivedQty(line.receivedQty());
            receipt.addItem(grnItem);

            poItem.setReceivedQty(poItem.getReceivedQty().add(line.receivedQty()));
            inventoryStockService.increase(warehouse, receivingLocation, product, batch, line.receivedQty());
        }

        refreshPoStatus(order);
        GoodsReceipt saved = goodsReceiptRepository.save(receipt);

        for (GoodsReceiptItem item : saved.getItems()) {
            inventoryStockService.recordMovement(
                    warehouse,
                    item.getProduct(),
                    item.getBatch(),
                    null,
                    receivingLocation,
                    item.getReceivedQty(),
                    MovementType.INBOUND_RECEIVE,
                    ReferenceType.GRN,
                    saved.getId(),
                    "Receive " + saved.getGrnNumber()
            );
            createPutawayTask(saved, item, receivingLocation);
        }

        GoodsReceiptResponse response = GoodsReceiptResponse.from(saved);
        idempotencyService.store(warehouseId, idempotencyKey, response);
        return response;
    }

    private void createPutawayTask(GoodsReceipt receipt, GoodsReceiptItem item, Location fromLocation) {
        PutawayTask task = new PutawayTask();
        task.setWarehouse(receipt.getWarehouse());
        task.setGoodsReceipt(receipt);
        task.setProduct(item.getProduct());
        task.setBatch(item.getBatch());
        task.setFromLocation(fromLocation);
        task.setSuggestedLocation(putawayStrategy.suggest(
                receipt.getWarehouse().getId(), item.getProduct(), item.getReceivedQty()));
        task.setQuantity(item.getReceivedQty());
        task.setStatus(PutawayTaskStatus.PENDING);
        putawayTaskRepository.save(task);
    }

    private Batch resolveBatch(Product product, ReceiveItemRequest line) {
        if (product.getTrackingType() == TrackingType.NONE) {
            return null;
        }
        if (product.getTrackingType() == TrackingType.BATCH) {
            String batchNumber = (line.batchNumber() == null || line.batchNumber().isBlank())
                    ? uniqueBatchNumber()
                    : line.batchNumber().trim().toUpperCase();
            return batchRepository.findByProductIdAndBatchNumberIgnoreCase(product.getId(), batchNumber)
                    .map(existing -> {
                        if (line.expiryDate() != null) {
                            existing.setExpiryDate(line.expiryDate());
                        }
                        if (line.manufactureDate() != null) {
                            existing.setManufactureDate(line.manufactureDate());
                        }
                        return existing;
                    })
                    .orElseGet(() -> {
                        Batch batch = new Batch();
                        batch.setProduct(product);
                        batch.setBatchNumber(batchNumber);
                        batch.setManufactureDate(line.manufactureDate());
                        batch.setExpiryDate(line.expiryDate());
                        return batchRepository.save(batch);
                    });
        }
        String serial = (line.batchNumber() == null || line.batchNumber().isBlank())
                ? uniqueBatchNumber()
                : line.batchNumber().trim().toUpperCase();
        return batchRepository.findByProductIdAndBatchNumberIgnoreCase(product.getId(), serial)
                .orElseGet(() -> {
                    Batch batch = new Batch();
                    batch.setProduct(product);
                    batch.setBatchNumber(serial);
                    batch.setManufactureDate(line.manufactureDate());
                    batch.setExpiryDate(line.expiryDate());
                    return batchRepository.save(batch);
                });
    }

    private void refreshPoStatus(PurchaseOrder order) {
        boolean anyReceived = order.getItems().stream()
                .anyMatch(item -> item.getReceivedQty().compareTo(BigDecimal.ZERO) > 0);
        boolean fullyReceived = order.getItems().stream()
                .allMatch(item -> item.getReceivedQty().compareTo(item.getOrderedQty()) >= 0);
        if (fullyReceived) {
            order.setStatus(PurchaseOrderStatus.RECEIVED);
        } else if (anyReceived) {
            order.setStatus(PurchaseOrderStatus.PARTIALLY_RECEIVED);
        }
    }

    private String uniqueGrnNumber() {
        for (int i = 0; i < 8; i++) {
            String candidate = documentNumberService.nextGrnNumber();
            if (!goodsReceiptRepository.existsByGrnNumber(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to allocate a unique GRN number");
    }

    private String uniqueBatchNumber() {
        return documentNumberService.nextBatchNumber();
    }
}
