package com.thanhnh.smartinventory.outbound.repository;

import com.thanhnh.smartinventory.outbound.domain.PackOrder;
import com.thanhnh.smartinventory.outbound.domain.PackOrderStatus;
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

public interface PackOrderRepository extends JpaRepository<PackOrder, UUID> {

    boolean existsByPackNumber(String packNumber);

    long countByWarehouseIdAndStatusAndDeletedAtIsNull(UUID warehouseId, PackOrderStatus status);

    @EntityGraph(attributePaths = {
            "warehouse",
            "salesOrder",
            "salesOrder.items",
            "salesOrder.items.product"
    })
    Optional<PackOrder> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @EntityGraph(attributePaths = {
            "warehouse",
            "salesOrder",
            "salesOrder.items",
            "salesOrder.items.product"
    })
    Optional<PackOrder> findBySalesOrderIdAndWarehouseId(UUID salesOrderId, UUID warehouseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p from PackOrder p
            where p.id = :id
              and p.warehouse.id = :warehouseId
              and p.deletedAt is null
            """)
    Optional<PackOrder> lockByIdAndWarehouseId(
            @Param("id") UUID id,
            @Param("warehouseId") UUID warehouseId
    );

    @EntityGraph(attributePaths = {"warehouse", "salesOrder"})
    @Query("""
            select p from PackOrder p
            where p.warehouse.id = :warehouseId
              and p.deletedAt is null
              and (:status is null or p.status = :status)
            """)
    Page<PackOrder> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("status") PackOrderStatus status,
            Pageable pageable
    );
}
