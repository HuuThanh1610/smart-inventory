package com.thanhnh.smartinventory.audit.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record SubmitCycleCountRequest(
        @NotEmpty @Valid List<SubmitCycleCountItemRequest> items
) {
}
