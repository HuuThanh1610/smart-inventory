package com.thanhnh.smartinventory.outbound.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.BadRequestException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.inbound.service.DocumentNumberService;
import com.thanhnh.smartinventory.outbound.domain.PackOrder;
import com.thanhnh.smartinventory.outbound.domain.PackOrderStatus;
import com.thanhnh.smartinventory.outbound.domain.SalesOrder;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderItem;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus;
import com.thanhnh.smartinventory.outbound.dto.PackOrderResponse;
import com.thanhnh.smartinventory.outbound.dto.ScanPackRequest;
import com.thanhnh.smartinventory.outbound.dto.StartPackRequest;
import com.thanhnh.smartinventory.outbound.repository.PackOrderRepository;
import com.thanhnh.smartinventory.outbound.repository.SalesOrderRepository;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.product.repository.ProductRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class PackOrderService {

    private final PackOrderRepository packOrderRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final ProductRepository productRepository;
    private final WarehouseAccessGuard warehouseAccessGuard;
    private final DocumentNumberService documentNumberService;

    public PackOrderService(
            PackOrderRepository packOrderRepository,
            SalesOrderRepository salesOrderRepository,
            ProductRepository productRepository,
            WarehouseAccessGuard warehouseAccessGuard,
            DocumentNumberService documentNumberService
    ) {
        this.packOrderRepository = packOrderRepository;
        this.salesOrderRepository = salesOrderRepository;
        this.productRepository = productRepository;
        this.warehouseAccessGuard = warehouseAccessGuard;
        this.documentNumberService = documentNumberService;
    }

    @Transactional(readOnly = true)
    public PageResponse<PackOrderResponse> search(PackOrderStatus status, Pageable pageable) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        return PageResponse.of(
                packOrderRepository.search(warehouseId, status, pageable).map(PackOrderResponse::summary)
        );
    }

    @Transactional(readOnly = true)
    public PackOrderResponse get(UUID id) {
        return PackOrderResponse.from(getEntity(id));
    }

    @Transactional
    public PackOrderResponse start(StartPackRequest request) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        return packOrderRepository.findBySalesOrderIdAndWarehouseId(request.salesOrderId(), warehouseId)
                .map(PackOrderResponse::from)
                .orElseGet(() -> createForOrder(request.salesOrderId(), warehouseId));
    }

    @Transactional
    public PackOrderResponse scan(UUID id, ScanPackRequest request) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        PackOrder packOrder = packOrderRepository.lockByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Pack order not found"));
        packOrder.getSalesOrder().getItems().forEach(item -> item.getProduct().getSku());
        if (packOrder.getStatus() != PackOrderStatus.IN_PROGRESS) {
            throw new BadRequestException("Pack order is already completed");
        }

        SalesOrder order = packOrder.getSalesOrder();
        Product product = findScannedProduct(request.barcodeOrSku());
        SalesOrderItem item = order.getItems().stream()
                .filter(line -> line.getProduct().getId().equals(product.getId()))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("Sản phẩm không thuộc đơn hàng này"));

        BigDecimal quantity = request.resolvedQuantity();
        if (item.getPackedQty().add(quantity).compareTo(item.getOrderedQty()) > 0) {
            throw new BadRequestException("Vượt quá số lượng cần đóng gói");
        }
        item.setPackedQty(item.getPackedQty().add(quantity));
        return PackOrderResponse.from(getEntity(id));
    }

    @Transactional
    public PackOrderResponse complete(UUID id, AuthenticatedUser user) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        PackOrder packOrder = packOrderRepository.lockByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Pack order not found"));
        packOrder.getSalesOrder().getItems().forEach(item -> item.getProduct().getSku());
        if (packOrder.getStatus() == PackOrderStatus.COMPLETED) {
            return PackOrderResponse.from(getEntity(id));
        }

        SalesOrder order = packOrder.getSalesOrder();
        boolean complete = order.getItems().stream()
                .allMatch(item -> item.getPackedQty().compareTo(item.getOrderedQty()) == 0);
        if (!complete) {
            throw new BadRequestException("Chưa đóng gói đủ 100% sản phẩm trong đơn");
        }

        packOrder.setStatus(PackOrderStatus.COMPLETED);
        packOrder.setPackedBy(user.getUsername());
        packOrder.setPackedAt(Instant.now());
        order.setStatus(SalesOrderStatus.PACKED);
        return PackOrderResponse.from(getEntity(id));
    }

    private PackOrderResponse createForOrder(UUID salesOrderId, UUID warehouseId) {
        SalesOrder order = salesOrderRepository.lockByIdAndWarehouseId(salesOrderId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Sales order not found"));
        if (order.getStatus() != SalesOrderStatus.PICKED) {
            throw new BadRequestException("Sales order must be PICKED before packing");
        }
        PackOrder packOrder = new PackOrder();
        packOrder.setWarehouse(order.getWarehouse());
        packOrder.setSalesOrder(order);
        packOrder.setPackNumber(uniquePackNumber());
        packOrder.setStatus(PackOrderStatus.IN_PROGRESS);
        PackOrder saved = packOrderRepository.save(packOrder);
        order.setPackOrder(saved);
        return PackOrderResponse.from(getEntity(saved.getId()));
    }

    private Product findScannedProduct(String barcodeOrSku) {
        String token = barcodeOrSku.trim();
        return productRepository.findByBarcodeIgnoreCase(token)
                .or(() -> productRepository.findBySkuIgnoreCase(token))
                .orElseThrow(() -> new BadRequestException("Sản phẩm không thuộc đơn hàng này"));
    }

    private PackOrder getEntity(UUID id) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        return packOrderRepository.findByIdAndWarehouseId(id, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Pack order not found"));
    }

    private String uniquePackNumber() {
        for (int i = 0; i < 8; i++) {
            String candidate = documentNumberService.nextPackNumber();
            if (!packOrderRepository.existsByPackNumber(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to allocate a unique pack number");
    }
}
