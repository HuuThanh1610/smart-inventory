package com.thanhnh.smartinventory.inbound.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderRequest(
        @NotBlank @Size(max = 255) String supplierName,
        LocalDate expectedDate,
        @Size(max = 500) String note,
        @NotEmpty @Valid List<PurchaseOrderItemRequest> items
) {
}
