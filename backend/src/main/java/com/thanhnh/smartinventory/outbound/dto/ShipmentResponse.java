package com.thanhnh.smartinventory.outbound.dto;

import com.thanhnh.smartinventory.outbound.domain.Carrier;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus;
import com.thanhnh.smartinventory.outbound.domain.Shipment;
import com.thanhnh.smartinventory.outbound.domain.ShipmentStatus;

import java.time.Instant;
import java.util.UUID;

public record ShipmentResponse(
        UUID id,
        UUID warehouseId,
        UUID salesOrderId,
        String soNumber,
        SalesOrderStatus salesOrderStatus,
        String customerName,
        UUID packOrderId,
        String packNumber,
        String shipmentNumber,
        Carrier carrier,
        String trackingNumber,
        String shippedBy,
        Instant shippedAt,
        ShipmentStatus status,
        Instant createdAt
) {
    public static ShipmentResponse from(Shipment shipment) {
        return new ShipmentResponse(
                shipment.getId(),
                shipment.getWarehouse().getId(),
                shipment.getSalesOrder().getId(),
                shipment.getSalesOrder().getSoNumber(),
                shipment.getSalesOrder().getStatus(),
                shipment.getSalesOrder().getCustomerName(),
                shipment.getPackOrder().getId(),
                shipment.getPackOrder().getPackNumber(),
                shipment.getShipmentNumber(),
                shipment.getCarrier(),
                shipment.getTrackingNumber(),
                shipment.getShippedBy(),
                shipment.getShippedAt(),
                shipment.getStatus(),
                shipment.getCreatedAt()
        );
    }
}
