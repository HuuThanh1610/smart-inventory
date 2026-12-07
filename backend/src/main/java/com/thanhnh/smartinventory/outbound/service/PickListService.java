package com.thanhnh.smartinventory.outbound.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.BadRequestException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.inventory.domain.MovementType;
import com.thanhnh.smartinventory.inventory.domain.ReferenceType;
import com.thanhnh.smartinventory.inventory.service.IdempotencyService;
import com.thanhnh.smartinventory.inventory.service.InventoryStockService;
import com.thanhnh.smartinventory.outbound.domain.PickList;
import com.thanhnh.smartinventory.outbound.domain.PickListStatus;
import com.thanhnh.smartinventory.outbound.domain.PickTask;
import com.thanhnh.smartinventory.outbound.domain.PickTaskStatus;
import com.thanhnh.smartinventory.outbound.domain.SalesOrder;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderItem;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus;
import com.thanhnh.smartinventory.outbound.dto.CompletePickRequest;
import com.thanhnh.smartinventory.outbound.dto.PickListResponse;
import com.thanhnh.smartinventory.outbound.repository.PickListRepository;
import com.thanhnh.smartinventory.warehouse.domain.Location;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class PickListService {

    private final PickListRepository pickListRepository;
    private final InventoryStockService inventoryStockService;
    private final OutboundLocationService outboundLocationService;
    private final WarehouseAccessGuard warehouseAccessGuard;
    private final IdempotencyService idempotencyService;

    public PickListService(
            PickListRepository pickListRepository,
            InventoryStockService inventoryStockService,
            OutboundLocationService outboundLocationService,
            WarehouseAccessGuard warehouseAccessGuard,
            IdempotencyService idempotencyService
    ) {
        this.pickListRepository = pickListRepository;
        this.inventoryStockService = inventoryStockService;
        this.outboundLocationService = outboundLocationService;
        this.warehouseAccessGuard = warehouseAccessGuard;
        this.idempotencyService = idempotencyService;
    }

    @Transactional(readOnly = true)
    public PageResponse<PickListResponse> search(PickListStatus status, Pageable pageable) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        return PageResponse.of(
                pickListRepository.search(warehouseId, status, pageable).map(PickListResponse::summary)
        );
    }

    @Transactional(readOnly = true)
    public PickListResponse get(UUID id) {
        return PickListResponse.from(getEntity(id));
    }

    @Transactional
    public PickListResponse complete(
            UUID id,
            CompletePickRequest request,
            String idempotencyKey,
            AuthenticatedUser user
    ) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        PickListResponse cached = cachedResponse(warehouseId, idempotencyKey);
        if (cached != null) {
            return cached;
        }

        PickList pickList = pickListRepository.lockByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Pick list not found"));
        pickList.getTasks().forEach(task -> {
            task.getFromLocation().getCode();
            task.getProduct().getSku();
            task.getSalesOrderItem().getId();
        });
        pickList.getSalesOrder().getItems().forEach(item -> item.getProduct().getSku());
        if (pickList.getStatus() == PickListStatus.COMPLETED) {
            PickListResponse already = PickListResponse.from(getEntity(id));
            idempotencyService.store(warehouseId, idempotencyKey, already);
            return already;
        }
        if (pickList.getStatus() == PickListStatus.CANCELLED) {
            throw new BadRequestException("Cannot complete a cancelled pick list");
        }
        if (pickList.getSalesOrder().getStatus() != SalesOrderStatus.ALLOCATED
                && pickList.getSalesOrder().getStatus() != SalesOrderStatus.PICKING) {
            throw new BadRequestException("Sales order must be ALLOCATED before picking");
        }

        Location packing = request != null && request.toLocationId() != null
                ? outboundLocationService.requireLocation(
                request.toLocationId(), warehouseId, "Packing location not found")
                : outboundLocationService.defaultPackingLocation(warehouseId);
        if (packing.getZone() == null || packing.getZone().getType() != com.thanhnh.smartinventory.warehouse.domain.ZoneType.PACKING) {
            throw new BadRequestException("Destination must be a PACKING location");
        }

        SalesOrder order = pickList.getSalesOrder();
        Map<UUID, BigDecimal> pickedByItem = new HashMap<>();
        for (PickTask task : pickList.getTasks()) {
            if (task.getStatus() == PickTaskStatus.COMPLETED) {
                continue;
            }
            inventoryStockService.moveAllocated(
                    pickList.getWarehouse(),
                    task.getFromLocation(),
                    packing,
                    task.getProduct(),
                    task.getBatch(),
                    task.getRequiredQty()
            );
            inventoryStockService.recordMovement(
                    pickList.getWarehouse(),
                    task.getProduct(),
                    task.getBatch(),
                    task.getFromLocation(),
                    packing,
                    task.getRequiredQty(),
                    MovementType.PICK,
                    ReferenceType.PICK_TASK,
                    task.getId(),
                    "Pick " + pickList.getPickNumber()
            );
            task.setToLocation(packing);
            task.setPickedQty(task.getRequiredQty());
            task.setStatus(PickTaskStatus.COMPLETED);
            pickedByItem.merge(task.getSalesOrderItem().getId(), task.getRequiredQty(), BigDecimal::add);
        }

        for (SalesOrderItem item : order.getItems()) {
            BigDecimal extra = pickedByItem.getOrDefault(item.getId(), BigDecimal.ZERO);
            item.setPickedQty(item.getPickedQty().add(extra));
        }

        pickList.setStatus(PickListStatus.COMPLETED);
        pickList.setAssignedTo(user.getUsername());
        pickList.setCompletedAt(Instant.now());
        order.setStatus(SalesOrderStatus.PICKED);

        PickListResponse response = PickListResponse.from(getEntity(id));
        idempotencyService.store(warehouseId, idempotencyKey, response);
        return response;
    }

    private PickList getEntity(UUID id) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        return pickListRepository.findByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Pick list not found"));
    }

    private PickListResponse cachedResponse(UUID warehouseId, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        return idempotencyService.find(warehouseId, idempotencyKey, PickListResponse.class).orElse(null);
    }
}
