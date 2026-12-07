package com.thanhnh.smartinventory.outbound.repository;

import com.thanhnh.smartinventory.outbound.domain.PickList;
import com.thanhnh.smartinventory.outbound.domain.PickListStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PickListRepository extends JpaRepository<PickList, UUID> {

    boolean existsByPickNumber(String pickNumber);

    long countByWarehouseIdAndStatusAndDeletedAtIsNull(UUID warehouseId, PickListStatus status);

    @EntityGraph(attributePaths = {
            "warehouse",
            "salesOrder",
            "salesOrder.items",
            "salesOrder.items.product",
            "tasks",
            "tasks.product",
            "tasks.batch",
            "tasks.fromLocation",
            "tasks.toLocation",
            "tasks.salesOrderItem"
    })
    Optional<PickList> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p from PickList p
            where p.id = :id
              and p.warehouse.id = :warehouseId
              and p.deletedAt is null
            """)
    Optional<PickList> lockByIdAndWarehouseId(
            @Param("id") UUID id,
            @Param("warehouseId") UUID warehouseId
    );

    @EntityGraph(attributePaths = {"warehouse", "salesOrder"})
    @Query("""
            select p from PickList p
            where p.warehouse.id = :warehouseId
              and p.deletedAt is null
              and (:status is null or p.status = :status)
            """)
    Page<PickList> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("status") PickListStatus status,
            Pageable pageable
    );
}
