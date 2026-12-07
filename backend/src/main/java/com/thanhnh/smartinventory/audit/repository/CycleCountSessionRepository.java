package com.thanhnh.smartinventory.audit.repository;

import com.thanhnh.smartinventory.audit.domain.CycleCountSession;
import com.thanhnh.smartinventory.audit.domain.CycleCountStatus;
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

public interface CycleCountSessionRepository extends JpaRepository<CycleCountSession, UUID> {

    boolean existsBySessionNumber(String sessionNumber);

    long countByWarehouseIdAndStatusAndDeletedAtIsNull(UUID warehouseId, CycleCountStatus status);

    @EntityGraph(attributePaths = {
            "warehouse",
            "zone",
            "items",
            "items.location",
            "items.product",
            "items.batch"
    })
    Optional<CycleCountSession> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s from CycleCountSession s
            where s.id = :id
              and s.warehouse.id = :warehouseId
              and s.deletedAt is null
            """)
    Optional<CycleCountSession> lockByIdAndWarehouseId(
            @Param("id") UUID id,
            @Param("warehouseId") UUID warehouseId
    );

    @EntityGraph(attributePaths = {"warehouse", "zone"})
    @Query("""
            select s from CycleCountSession s
            where s.warehouse.id = :warehouseId
              and s.deletedAt is null
              and (:status is null or s.status = :status)
            """)
    Page<CycleCountSession> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("status") CycleCountStatus status,
            Pageable pageable
    );
}
