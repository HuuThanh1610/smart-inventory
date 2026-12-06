package com.thanhnh.smartinventory.transfer.dto;

import jakarta.validation.Valid;

import java.util.List;

public record ReceiveTransferRequest(
        @Valid List<ReceiveTransferItemRequest> items
) {
}
