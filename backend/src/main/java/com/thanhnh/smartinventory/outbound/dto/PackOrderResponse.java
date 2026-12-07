package com.thanhnh.smartinventory.outbound.dto;

import com.thanhnh.smartinventory.outbound.domain.PackOrder;
import com.thanhnh.smartinventory.outbound.domain.PackOrderStatus;
import com.thanhnh.smartinventory.outbound.domain.SalesOrder;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PackOrderResponse(
        UUID id,
        UUID warehouseId,
        UUID salesOrderId,
        String soNumber,
        SalesOrderStatus salesOrderStatus,
        String customerName,
        String packNumber,
        String packedBy,
        Instant packedAt,
        BigDecimal packageWeight,
        PackOrderStatus status,
        List<SalesOrderItemResponse> items,
        boolean fullyPacked,
        Instant createdAt,
        Instant updatedAt
) {
    public static PackOrderResponse from(PackOrder packOrder) {
        SalesOrder order = packOrder.getSalesOrder();
        List<SalesOrderItemResponse> items = order.getItems().stream().map(SalesOrderItemResponse::from).toList();
        boolean fullyPacked = order.getItems().stream()
                .allMatch(item -> item.getPackedQty().compareTo(item.getOrderedQty()) == 0);
        return new PackOrderResponse(
                packOrder.getId(),
                packOrder.getWarehouse().getId(),
                order.getId(),
                order.getSoNumber(),
                order.getStatus(),
                order.getCustomerName(),
                packOrder.getPackNumber(),
                packOrder.getPackedBy(),
                packOrder.getPackedAt(),
                packOrder.getPackageWeight(),
                packOrder.getStatus(),
                items,
                fullyPacked,
                packOrder.getCreatedAt(),
                packOrder.getUpdatedAt()
        );
    }

    public static PackOrderResponse summary(PackOrder packOrder) {
        SalesOrder order = packOrder.getSalesOrder();
        return new PackOrderResponse(
                packOrder.getId(),
                packOrder.getWarehouse().getId(),
                order.getId(),
                order.getSoNumber(),
                order.getStatus(),
                order.getCustomerName(),
                packOrder.getPackNumber(),
                packOrder.getPackedBy(),
                packOrder.getPackedAt(),
                packOrder.getPackageWeight(),
                packOrder.getStatus(),
                List.of(),
                false,
                packOrder.getCreatedAt(),
                packOrder.getUpdatedAt()
        );
    }
}
