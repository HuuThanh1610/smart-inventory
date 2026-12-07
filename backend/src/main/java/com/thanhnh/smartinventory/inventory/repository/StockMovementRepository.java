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

    @Query(value = """
            select (m.created_at at time zone 'UTC')::date as day,
                   m.movement_type,
                   coalesce(sum(m.quantity), 0)
            from stock_movements m
            where m.warehouse_id = :warehouseId
              and m.created_at >= :from
              and m.created_at < :to
              and m.movement_type in ('INBOUND_RECEIVE', 'SHIP')
            group by day, m.movement_type
            order by day
            """, nativeQuery = true)
    List<Object[]> sumInboundOutboundByDay(
            @Param("warehouseId") UUID warehouseId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query("""
            select p.id, p.sku, p.name, coalesce(sum(m.quantity), 0)
            from StockMovement m
            join m.product p
            where m.warehouse.id = :warehouseId
              and m.movementType = com.thanhnh.smartinventory.inventory.domain.MovementType.SHIP
              and m.createdAt >= :from
              and m.createdAt < :to
            group by p.id, p.sku, p.name
            order by coalesce(sum(m.quantity), 0) desc, p.sku
            """)
    List<Object[]> topShippedSkus(
            @Param("warehouseId") UUID warehouseId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );
}
