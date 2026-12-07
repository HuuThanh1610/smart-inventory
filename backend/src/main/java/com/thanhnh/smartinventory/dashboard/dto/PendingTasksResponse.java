package com.thanhnh.smartinventory.dashboard.dto;

public record PendingTasksResponse(
        long putawayPending,
        long pickPending,
        long packInProgress,
        long returnPending,
        long cycleCountPendingApproval
) {
}
