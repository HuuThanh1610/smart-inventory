package com.thanhnh.smartinventory.audit.dto;

import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateCycleCountRequest(
        UUID zoneId,
        Boolean blindCount,
        @Size(max = 500) String note
) {
    public boolean resolvedBlindCount() {
        return blindCount == null || blindCount;
    }
}
