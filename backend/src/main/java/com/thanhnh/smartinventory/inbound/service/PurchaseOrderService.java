package com.thanhnh.smartinventory.inbound.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.BadRequestException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.inbound.domain.PurchaseOrder;
import com.thanhnh.smartinventory.inbound.domain.PurchaseOrderItem;
import com.thanhnh.smartinventory.inbound.domain.PurchaseOrderStatus;
import com.thanhnh.smartinventory.inbound.dto.PurchaseOrderItemRequest;
import com.thanhnh.smartinventory.inbound.dto.PurchaseOrderRequest;
import com.thanhnh.smartinventory.inbound.dto.PurchaseOrderResponse;
import com.thanhnh.smartinventory.inbound.repository.PurchaseOrderRepository;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.product.repository.ProductRepository;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.service.WarehouseService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final ProductRepository productRepository;
    private final WarehouseService warehouseService;
    private final WarehouseAccessGuard warehouseAccessGuard;
    private final DocumentNumberService documentNumberService;

    public PurchaseOrderService(
            PurchaseOrderRepository purchaseOrderRepository,
            ProductRepository productRepository,
            WarehouseService warehouseService,
            WarehouseAccessGuard warehouseAccessGuard,
            DocumentNumberService documentNumberService
    ) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.productRepository = productRepository;
        this.warehouseService = warehouseService;
        this.warehouseAccessGuard = warehouseAccessGuard;
        this.documentNumberService = documentNumberService;
    }

    @Transactional(readOnly = true)
    public PageResponse<PurchaseOrderResponse> search(String keyword, PurchaseOrderStatus status, Pageable pageable) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        String q = keyword == null || keyword.isBlank() ? "" : keyword.trim();
        return PageResponse.of(
                purchaseOrderRepository.search(warehouseId, q, status, pageable).map(PurchaseOrderResponse::summary)
        );
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse get(UUID id) {
        return PurchaseOrderResponse.from(getEntity(id));
    }

    @Transactional
    public PurchaseOrderResponse create(PurchaseOrderRequest request) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        Warehouse warehouse = warehouseService.getEntity(warehouseId);
        PurchaseOrder order = new PurchaseOrder();
        order.setWarehouse(warehouse);
        order.setPoNumber(uniquePoNumber());
        order.setStatus(PurchaseOrderStatus.DRAFT);
        apply(order, request);
        return PurchaseOrderResponse.from(purchaseOrderRepository.save(order));
    }

    @Transactional
    public PurchaseOrderResponse update(UUID id, PurchaseOrderRequest request) {
        PurchaseOrder order = getEntity(id);
        assertDraft(order);
        order.getItems().clear();
        apply(order, request);
        return PurchaseOrderResponse.from(order);
    }

    @Transactional
    public PurchaseOrderResponse confirm(UUID id) {
        PurchaseOrder order = getEntity(id);
        assertDraft(order);
        if (order.getItems().isEmpty()) {
            throw new BadRequestException("Cannot confirm a purchase order without items");
        }
        order.setStatus(PurchaseOrderStatus.CONFIRMED);
        return PurchaseOrderResponse.from(order);
    }

    @Transactional
    public PurchaseOrderResponse cancel(UUID id) {
        PurchaseOrder order = getEntity(id);
        if (order.getStatus() != PurchaseOrderStatus.DRAFT && order.getStatus() != PurchaseOrderStatus.CONFIRMED) {
            throw new BadRequestException("Only DRAFT or CONFIRMED purchase orders can be cancelled");
        }
        boolean alreadyReceived = order.getItems().stream()
                .anyMatch(item -> item.getReceivedQty().compareTo(BigDecimal.ZERO) > 0);
        if (alreadyReceived) {
            throw new BadRequestException("Cannot cancel a purchase order that already has receipts");
        }
        order.setStatus(PurchaseOrderStatus.CANCELLED);
        return PurchaseOrderResponse.from(order);
    }

    public PurchaseOrder getEntity(UUID id) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        return purchaseOrderRepository.findByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found"));
    }

    private void apply(PurchaseOrder order, PurchaseOrderRequest request) {
        order.setSupplierName(request.supplierName().trim());
        order.setExpectedDate(request.expectedDate());
        order.setNote(request.note());
        Set<UUID> seen = new HashSet<>();
        for (PurchaseOrderItemRequest itemRequest : request.items()) {
            if (!seen.add(itemRequest.productId())) {
                throw new BadRequestException("Duplicate product in purchase order");
            }
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setProduct(product);
            item.setOrderedQty(itemRequest.orderedQty());
            item.setReceivedQty(BigDecimal.ZERO);
            order.addItem(item);
        }
    }

    private void assertDraft(PurchaseOrder order) {
        if (order.getStatus() != PurchaseOrderStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT purchase orders can be edited");
        }
    }

    private String uniquePoNumber() {
        for (int i = 0; i < 8; i++) {
            String candidate = documentNumberService.nextPoNumber();
            if (!purchaseOrderRepository.existsByPoNumber(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to allocate a unique PO number");
    }
}
