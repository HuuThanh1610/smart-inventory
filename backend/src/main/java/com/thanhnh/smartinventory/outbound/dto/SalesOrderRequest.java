package com.thanhnh.smartinventory.outbound.dto;

import com.thanhnh.smartinventory.outbound.domain.SalesChannel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SalesOrderRequest(
        @NotNull SalesChannel channel,
        @NotBlank @Size(max = 255) String customerName,
        @Size(max = 40) String customerPhone,
        @Size(max = 500) String shippingAddress,
        @Size(max = 500) String note,
        @NotEmpty @Valid List<SalesOrderItemRequest> items
) {
}
