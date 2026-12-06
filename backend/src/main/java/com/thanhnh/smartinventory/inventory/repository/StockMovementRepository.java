package com.thanhnh.smartinventory.inventory.repository;

import com.thanhnh.smartinventory.inventory.domain.MovementType;
import com.thanhnh.smartinventory.inventory.domain.ReferenceType;
import com.thanhnh.smartinventory.inventory.domain.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    List<StockMovement> findByWarehouseIdAndReferenceTypeAndReferenceIdOrderByCreatedAtAsc(
            UUID warehouseId,
            ReferenceType referenceType,
            UUID referenceId
    );

    List<StockMovement> findByWarehouseIdOrderByCreatedAtDesc(UUID warehouseId);

    @EntityGraph(attributePaths = {"warehouse", "product", "batch", "fromLocation", "toLocation"})
    @Query("""
            select m from StockMovement m
            where m.warehouse.id = :warehouseId
              and (:productId is null or m.product.id = :productId)
              and (:movementType is null or m.movementType = :movementType)
              and (:referenceType is null or m.referenceType = :referenceType)
              and m.createdAt >= :fromDate
              and m.createdAt <= :toDate
            """)
    Page<StockMovement> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("productId") UUID productId,
            @Param("movementType") MovementType movementType,
            @Param("referenceType") ReferenceType referenceType,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable
    );
}
