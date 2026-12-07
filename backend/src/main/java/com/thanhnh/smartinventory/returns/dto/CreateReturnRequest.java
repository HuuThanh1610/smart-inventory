package com.thanhnh.smartinventory.returns.dto;

import com.thanhnh.smartinventory.returns.domain.ReturnReason;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateReturnRequest(
        UUID salesOrderId,
        @NotNull ReturnReason reason,
        UUID quarantineLocationId,
        @Size(max = 500) String note,
        @Valid List<ReturnItemRequest> items
) {
}
