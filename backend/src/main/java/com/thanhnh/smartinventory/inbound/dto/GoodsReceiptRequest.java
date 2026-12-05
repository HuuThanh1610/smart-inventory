package com.thanhnh.smartinventory.inbound.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record GoodsReceiptRequest(
        @NotNull UUID purchaseOrderId,
        @NotNull UUID receivingLocationId,
        @Size(max = 500) String note,
        @NotEmpty @Valid List<ReceiveItemRequest> items
) {
}
