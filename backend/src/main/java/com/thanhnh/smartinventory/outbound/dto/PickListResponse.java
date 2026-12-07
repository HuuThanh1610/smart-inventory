package com.thanhnh.smartinventory.outbound.dto;

import com.thanhnh.smartinventory.outbound.domain.PickList;
import com.thanhnh.smartinventory.outbound.domain.PickListStatus;
import com.thanhnh.smartinventory.outbound.domain.PickTask;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record PickListResponse(
        UUID id,
        UUID warehouseId,
        String pickNumber,
        UUID salesOrderId,
        String soNumber,
        SalesOrderStatus salesOrderStatus,
        String customerName,
        PickListStatus status,
        String assignedTo,
        Instant completedAt,
        List<PickTaskResponse> tasks,
        Instant createdAt,
        Instant updatedAt
) {
    public static PickListResponse from(PickList pickList) {
        List<PickTaskResponse> tasks = pickList.getTasks().stream()
                .sorted(routeComparator())
                .map(PickTaskResponse::from)
                .toList();
        return new PickListResponse(
                pickList.getId(),
                pickList.getWarehouse().getId(),
                pickList.getPickNumber(),
                pickList.getSalesOrder().getId(),
                pickList.getSalesOrder().getSoNumber(),
                pickList.getSalesOrder().getStatus(),
                pickList.getSalesOrder().getCustomerName(),
                pickList.getStatus(),
                pickList.getAssignedTo(),
                pickList.getCompletedAt(),
                tasks,
                pickList.getCreatedAt(),
                pickList.getUpdatedAt()
        );
    }

    public static PickListResponse summary(PickList pickList) {
        return new PickListResponse(
                pickList.getId(),
                pickList.getWarehouse().getId(),
                pickList.getPickNumber(),
                pickList.getSalesOrder().getId(),
                pickList.getSalesOrder().getSoNumber(),
                pickList.getSalesOrder().getStatus(),
                pickList.getSalesOrder().getCustomerName(),
                pickList.getStatus(),
                pickList.getAssignedTo(),
                pickList.getCompletedAt(),
                List.of(),
                pickList.getCreatedAt(),
                pickList.getUpdatedAt()
        );
    }

    private static Comparator<PickTask> routeComparator() {
        return Comparator
                .comparing((PickTask task) -> blank(task.getFromLocation().getAisle()))
                .thenComparing(task -> blank(task.getFromLocation().getRack()))
                .thenComparing(task -> blank(task.getFromLocation().getShelf()))
                .thenComparing(task -> blank(task.getFromLocation().getBin()))
                .thenComparing(task -> blank(task.getFromLocation().getCode()));
    }

    private static String blank(String value) {
        return value == null ? "" : value;
    }
}
