package com.thanhnh.smartinventory.outbound.dto;

import com.thanhnh.smartinventory.outbound.domain.Carrier;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateShipmentRequest(
        @NotNull UUID salesOrderId,
        @NotNull Carrier carrier,
        @NotBlank @Size(max = 80) String trackingNumber
) {
}
