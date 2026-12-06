package com.thanhnh.smartinventory.transfer.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record WarehouseTransferRequest(
        @NotNull UUID toWarehouseId,
        @Size(max = 500) String note,
        @NotEmpty @Valid List<WarehouseTransferItemRequest> items
) {
}
