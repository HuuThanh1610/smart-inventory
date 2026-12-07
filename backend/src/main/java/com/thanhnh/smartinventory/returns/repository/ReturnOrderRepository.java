package com.thanhnh.smartinventory.returns.repository;

import com.thanhnh.smartinventory.returns.domain.ReturnOrder;
import com.thanhnh.smartinventory.returns.domain.ReturnReason;
import com.thanhnh.smartinventory.returns.domain.ReturnStatus;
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

public interface ReturnOrderRepository extends JpaRepository<ReturnOrder, UUID> {

    boolean existsByRmaNumber(String rmaNumber);

    long countByWarehouseIdAndStatusAndDeletedAtIsNull(UUID warehouseId, ReturnStatus status);

    @EntityGraph(attributePaths = {
            "warehouse",
            "salesOrder",
            "quarantineLocation",
            "items",
            "items.product",
            "items.batch",
            "items.restockLocation"
    })
    Optional<ReturnOrder> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from ReturnOrder r
            where r.id = :id
              and r.warehouse.id = :warehouseId
              and r.deletedAt is null
            """)
    Optional<ReturnOrder> lockByIdAndWarehouseId(
            @Param("id") UUID id,
            @Param("warehouseId") UUID warehouseId
    );

    @EntityGraph(attributePaths = {"warehouse", "salesOrder", "quarantineLocation"})
    @Query("""
            select r from ReturnOrder r
            where r.warehouse.id = :warehouseId
              and r.deletedAt is null
              and (:status is null or r.status = :status)
              and (:reason is null or r.reason = :reason)
              and (:keyword = ''
                   or lower(r.rmaNumber) like concat('%', lower(:keyword), '%')
                   or (r.salesOrder is not null and lower(r.salesOrder.soNumber) like concat('%', lower(:keyword), '%')))
            """)
    Page<ReturnOrder> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("status") ReturnStatus status,
            @Param("reason") ReturnReason reason,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
