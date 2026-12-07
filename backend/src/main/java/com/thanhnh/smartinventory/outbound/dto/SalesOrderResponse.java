package com.thanhnh.smartinventory.outbound.dto;

import com.thanhnh.smartinventory.outbound.domain.SalesChannel;
import com.thanhnh.smartinventory.outbound.domain.SalesOrder;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SalesOrderResponse(
        UUID id,
        UUID warehouseId,
        String soNumber,
        SalesChannel channel,
        String customerName,
        String customerPhone,
        String shippingAddress,
        SalesOrderStatus status,
        String note,
        List<SalesOrderItemResponse> items,
        PickListResponse pickList,
        PackOrderResponse packOrder,
        ShipmentResponse shipment,
        Instant createdAt,
        Instant updatedAt
) {
    public static SalesOrderResponse from(SalesOrder order) {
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
                order.getPickList() == null ? null : PickListResponse.summary(order.getPickList()),
                order.getPackOrder() == null ? null : PackOrderResponse.from(order.getPackOrder()),
                order.getShipment() == null ? null : ShipmentResponse.from(order.getShipment()),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    public static SalesOrderResponse summary(SalesOrder order) {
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
                List.of(),
                null,
                null,
                null,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
