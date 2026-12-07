package com.thanhnh.smartinventory.outbound.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.BadRequestException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.inbound.service.DocumentNumberService;
import com.thanhnh.smartinventory.inventory.domain.InventoryStock;
import com.thanhnh.smartinventory.inventory.repository.InventoryStockRepository;
import com.thanhnh.smartinventory.inventory.service.InventoryStockService;
import com.thanhnh.smartinventory.outbound.domain.PickList;
import com.thanhnh.smartinventory.outbound.domain.PickListStatus;
import com.thanhnh.smartinventory.outbound.domain.PickTask;
import com.thanhnh.smartinventory.outbound.domain.PickTaskStatus;
import com.thanhnh.smartinventory.outbound.domain.SalesChannel;
import com.thanhnh.smartinventory.outbound.domain.SalesOrder;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderItem;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus;
import com.thanhnh.smartinventory.outbound.dto.PackOrderResponse;
import com.thanhnh.smartinventory.outbound.dto.PickListResponse;
import com.thanhnh.smartinventory.outbound.dto.SalesOrderItemRequest;
import com.thanhnh.smartinventory.outbound.dto.SalesOrderItemResponse;
import com.thanhnh.smartinventory.outbound.dto.SalesOrderRequest;
import com.thanhnh.smartinventory.outbound.dto.SalesOrderResponse;
import com.thanhnh.smartinventory.outbound.dto.ShipmentResponse;
import com.thanhnh.smartinventory.outbound.repository.PickListRepository;
import com.thanhnh.smartinventory.outbound.repository.SalesOrderRepository;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.product.repository.ProductRepository;
import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.service.WarehouseService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class SalesOrderService {

    private final SalesOrderRepository salesOrderRepository;
    private final PickListRepository pickListRepository;
    private final ProductRepository productRepository;
    private final InventoryStockRepository inventoryStockRepository;
    private final InventoryStockService inventoryStockService;
    private final WarehouseService warehouseService;
    private final WarehouseAccessGuard warehouseAccessGuard;
    private final DocumentNumberService documentNumberService;

    public SalesOrderService(
            SalesOrderRepository salesOrderRepository,
            PickListRepository pickListRepository,
            ProductRepository productRepository,
            InventoryStockRepository inventoryStockRepository,
            InventoryStockService inventoryStockService,
            WarehouseService warehouseService,
            WarehouseAccessGuard warehouseAccessGuard,
            DocumentNumberService documentNumberService
    ) {
        this.salesOrderRepository = salesOrderRepository;
        this.pickListRepository = pickListRepository;
        this.productRepository = productRepository;
        this.inventoryStockRepository = inventoryStockRepository;
        this.inventoryStockService = inventoryStockService;
        this.warehouseService = warehouseService;
        this.warehouseAccessGuard = warehouseAccessGuard;
        this.documentNumberService = documentNumberService;
    }

    @Transactional(readOnly = true)
    public PageResponse<SalesOrderResponse> search(
            SalesOrderStatus status,
            SalesChannel channel,
            String keyword,
            Pageable pageable
    ) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        return PageResponse.of(
                salesOrderRepository.search(
                        warehouseId,
                        status,
                        channel,
                        blankToEmpty(keyword),
                        pageable
                ).map(SalesOrderResponse::summary)
        );
    }

    @Transactional(readOnly = true)
    public SalesOrderResponse get(UUID id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public SalesOrderResponse create(SalesOrderRequest request) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        Warehouse warehouse = warehouseService.getEntity(warehouseId);
        SalesOrder order = new SalesOrder();
        order.setWarehouse(warehouse);
        order.setSoNumber(uniqueSoNumber());
        order.setStatus(SalesOrderStatus.DRAFT);
        apply(order, request);
        return SalesOrderResponse.from(salesOrderRepository.save(order));
    }

    @Transactional
    public SalesOrderResponse update(UUID id, SalesOrderRequest request) {
        SalesOrder order = getEntity(id);
        assertDraft(order);
        order.getItems().clear();
        apply(order, request);
        return SalesOrderResponse.from(order);
    }

    @Transactional
    public SalesOrderResponse confirm(UUID id) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        SalesOrder order = salesOrderRepository.lockByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Sales order not found"));
        initializeForMutation(order);
        assertDraft(order);
        if (order.getItems().isEmpty()) {
            throw new BadRequestException("Cannot confirm a sales order without items");
        }

        List<PickTask> plannedTasks = new ArrayList<>();
        for (SalesOrderItem item : order.getItems()) {
            plannedTasks.addAll(allocateItem(order.getWarehouse(), item));
        }

        plannedTasks.sort(routeComparator());

        PickList pickList = new PickList();
        pickList.setWarehouse(order.getWarehouse());
        pickList.setPickNumber(uniquePickNumber());
        pickList.setSalesOrder(order);
        pickList.setStatus(PickListStatus.PENDING);
        for (PickTask task : plannedTasks) {
            pickList.addTask(task);
        }
        PickList savedPickList = pickListRepository.saveAndFlush(pickList);
        order.setPickList(savedPickList);
        order.setStatus(SalesOrderStatus.ALLOCATED);

        return toResponse(order);
    }

    @Transactional
    public SalesOrderResponse cancel(UUID id) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        SalesOrder order = salesOrderRepository.lockByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Sales order not found"));
        initializeForMutation(order);

        if (order.getStatus() == SalesOrderStatus.DRAFT) {
            order.setStatus(SalesOrderStatus.CANCELLED);
            return toResponse(order);
        }
        if (order.getStatus() != SalesOrderStatus.ALLOCATED) {
            throw new BadRequestException("Cannot cancel a sales order that is already " + order.getStatus());
        }

        PickList pickList = order.getPickList();
        if (pickList != null && pickList.getStatus() != PickListStatus.CANCELLED) {
            for (PickTask task : pickList.getTasks()) {
                if (task.getStatus() == PickTaskStatus.COMPLETED) {
                    throw new BadRequestException("Cannot cancel a sales order that already has picked items");
                }
                inventoryStockService.releaseAllocation(
                        order.getWarehouse(),
                        task.getFromLocation(),
                        task.getProduct(),
                        task.getBatch(),
                        task.getRequiredQty()
                );
            }
            pickList.setStatus(PickListStatus.CANCELLED);
        }
        for (SalesOrderItem item : order.getItems()) {
            item.setAllocatedQty(BigDecimal.ZERO);
        }
        order.setStatus(SalesOrderStatus.CANCELLED);
        return toResponse(order);
    }

    public SalesOrder getEntity(UUID id) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        SalesOrder order = salesOrderRepository.findByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Sales order not found"));
        initializeForRead(order);
        return order;
    }

    private void initializeForMutation(SalesOrder order) {
        order.getItems().size();
        order.getItems().forEach(item -> item.getProduct().getSku());
        if (order.getPickList() != null) {
            order.getPickList().getTasks().forEach(task -> {
                task.getFromLocation().getCode();
                task.getProduct().getSku();
                if (task.getBatch() != null) {
                    task.getBatch().getBatchNumber();
                }
            });
        }
    }

    private SalesOrderResponse toResponse(SalesOrder order) {
        initializeForRead(order);
        PickListResponse pickList = null;
        if (order.getPickList() != null) {
            PickList loaded = pickListRepository.findByIdAndWarehouseId(
                    order.getPickList().getId(),
                    order.getWarehouse().getId()
            ).orElse(order.getPickList());
            pickList = PickListResponse.from(loaded);
        }
        PackOrderResponse packOrder = order.getPackOrder() == null ? null : PackOrderResponse.from(order.getPackOrder());
        ShipmentResponse shipment = order.getShipment() == null ? null : ShipmentResponse.from(order.getShipment());
        return new SalesOrderResponse(
                order.getId(),
                order.getWarehouse().getId(),
                order.getSoNumber(),
                order.getChannel(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getShippingAddress(),
                order.getStatus(),
                order.getNote(),
                order.getItems().stream().map(SalesOrderItemResponse::from).toList(),
                pickList,
                packOrder,
                shipment,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    private void initializeForRead(SalesOrder order) {
        order.getItems().forEach(item -> item.getProduct().getSku());
        if (order.getPickList() != null) {
            order.getPickList().getPickNumber();
        }
        if (order.getPackOrder() != null) {
            order.getPackOrder().getPackNumber();
            order.getPackOrder().getSalesOrder().getItems().forEach(item -> item.getProduct().getSku());
        }
        if (order.getShipment() != null) {
            order.getShipment().getShipmentNumber();
            if (order.getShipment().getPackOrder() != null) {
                order.getShipment().getPackOrder().getPackNumber();
            }
        }
    }

    private List<PickTask> allocateItem(Warehouse warehouse, SalesOrderItem item) {
        Product product = item.getProduct();
        BigDecimal remaining = item.getOrderedQty();
        List<InventoryStock> candidates = inventoryStockRepository.lockAvailableStorageByProduct(
                warehouse.getId(),
                product.getId()
        );
        BigDecimal available = candidates.stream()
                .map(InventoryStock::getQuantityAvailable)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (available.compareTo(remaining) < 0) {
            throw new BadRequestException("Không đủ tồn khả dụng cho SKU " + product.getSku());
        }

        List<PickTask> tasks = new ArrayList<>();
        for (InventoryStock stock : candidates) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal take = stock.getQuantityAvailable().min(remaining);
            if (take.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            inventoryStockService.allocate(
                    warehouse,
                    stock.getLocation(),
                    product,
                    stock.getBatch(),
                    take
            );

            PickTask task = new PickTask();
            task.setSalesOrderItem(item);
            task.setProduct(product);
            task.setBatch(stock.getBatch());
            task.setFromLocation(stock.getLocation());
            task.setRequiredQty(take);
            task.setPickedQty(BigDecimal.ZERO);
            task.setStatus(PickTaskStatus.PENDING);
            tasks.add(task);

            remaining = remaining.subtract(take);
        }
        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("Không đủ tồn khả dụng cho SKU " + product.getSku());
        }
        item.setAllocatedQty(item.getOrderedQty());
        return tasks;
    }

    private void apply(SalesOrder order, SalesOrderRequest request) {
        order.setChannel(request.channel());
        order.setCustomerName(request.customerName().trim());
        order.setCustomerPhone(blankToNull(request.customerPhone()));
        order.setShippingAddress(blankToNull(request.shippingAddress()));
        order.setNote(request.note());
        Set<UUID> seen = new HashSet<>();
        for (SalesOrderItemRequest itemRequest : request.items()) {
            if (!seen.add(itemRequest.productId())) {
                throw new BadRequestException("Duplicate product in sales order");
            }
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
            SalesOrderItem item = new SalesOrderItem();
            item.setProduct(product);
            item.setOrderedQty(itemRequest.orderedQty());
            item.setAllocatedQty(BigDecimal.ZERO);
            item.setPickedQty(BigDecimal.ZERO);
            item.setPackedQty(BigDecimal.ZERO);
            order.addItem(item);
        }
    }

    private void assertDraft(SalesOrder order) {
        if (order.getStatus() != SalesOrderStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT sales orders can be edited");
        }
    }

    private String uniqueSoNumber() {
        for (int i = 0; i < 8; i++) {
            String candidate = documentNumberService.nextSoNumber();
            if (!salesOrderRepository.existsBySoNumber(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to allocate a unique sales order number");
    }

    private String uniquePickNumber() {
        for (int i = 0; i < 8; i++) {
            String candidate = documentNumberService.nextPickNumber();
            if (!pickListRepository.existsByPickNumber(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to allocate a unique pick number");
    }

    private Comparator<PickTask> routeComparator() {
        return Comparator
                .comparing((PickTask task) -> blank(task.getFromLocation().getAisle()))
                .thenComparing(task -> blank(task.getFromLocation().getRack()))
                .thenComparing(task -> blank(task.getFromLocation().getShelf()))
                .thenComparing(task -> blank(task.getFromLocation().getBin()))
                .thenComparing(task -> blank(task.getFromLocation().getCode()));
    }

    private String blank(String value) {
        return value == null ? "" : value;
    }

    private String blankToEmpty(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
