package com.thanhnh.smartinventory.returns.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record InspectReturnRequest(
        @NotEmpty @Valid List<InspectReturnItemRequest> items
) {
}
