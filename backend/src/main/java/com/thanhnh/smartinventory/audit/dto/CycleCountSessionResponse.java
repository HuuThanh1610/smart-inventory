package com.thanhnh.smartinventory.audit.dto;

import com.thanhnh.smartinventory.audit.domain.CycleCountSession;
import com.thanhnh.smartinventory.audit.domain.CycleCountStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CycleCountSessionResponse(
        UUID id,
        UUID warehouseId,
        String sessionNumber,
        UUID zoneId,
        String zoneCode,
        boolean blindCount,
        CycleCountStatus status,
        String assignedTo,
        String approvedBy,
        Instant approvedAt,
        String note,
        List<CycleCountItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
    public static CycleCountSessionResponse from(CycleCountSession session, boolean hideSystemQty) {
        return new CycleCountSessionResponse(
                session.getId(),
                session.getWarehouse().getId(),
                session.getSessionNumber(),
                session.getZone() == null ? null : session.getZone().getId(),
                session.getZone() == null ? null : session.getZone().getCode(),
                session.isBlindCount(),
                session.getStatus(),
                session.getAssignedTo(),
                session.getApprovedBy(),
                session.getApprovedAt(),
                session.getNote(),
                session.getItems().stream().map(item -> CycleCountItemResponse.from(item, hideSystemQty)).toList(),
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }

    public static CycleCountSessionResponse summary(CycleCountSession session) {
        return new CycleCountSessionResponse(
                session.getId(),
                session.getWarehouse().getId(),
                session.getSessionNumber(),
                session.getZone() == null ? null : session.getZone().getId(),
                session.getZone() == null ? null : session.getZone().getCode(),
                session.isBlindCount(),
                session.getStatus(),
                session.getAssignedTo(),
                session.getApprovedBy(),
                session.getApprovedAt(),
                session.getNote(),
                List.of(),
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }
}
