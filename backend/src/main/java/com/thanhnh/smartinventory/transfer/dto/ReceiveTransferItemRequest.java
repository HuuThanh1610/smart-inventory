package com.thanhnh.smartinventory.transfer.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ReceiveTransferItemRequest(
        @NotNull UUID itemId,
        @NotNull UUID toLocationId
) {
}
