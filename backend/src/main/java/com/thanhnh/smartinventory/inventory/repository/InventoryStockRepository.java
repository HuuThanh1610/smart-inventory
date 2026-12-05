package com.thanhnh.smartinventory.inventory.repository;

import com.thanhnh.smartinventory.inventory.domain.InventoryStock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryStockRepository extends JpaRepository<InventoryStock, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s from InventoryStock s
            where s.warehouse.id = :warehouseId
              and s.location.id = :locationId
              and s.product.id = :productId
              and s.batch.id = :batchId
              and s.deletedAt is null
            """)
    Optional<InventoryStock> lockByBatch(
            @Param("warehouseId") UUID warehouseId,
            @Param("locationId") UUID locationId,
            @Param("productId") UUID productId,
            @Param("batchId") UUID batchId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s from InventoryStock s
            where s.warehouse.id = :warehouseId
              and s.location.id = :locationId
              and s.product.id = :productId
              and s.batch is null
              and s.deletedAt is null
            """)
    Optional<InventoryStock> lockWithoutBatch(
            @Param("warehouseId") UUID warehouseId,
            @Param("locationId") UUID locationId,
            @Param("productId") UUID productId
    );

    @Query("""
            select coalesce(sum(s.quantityOnHand), 0) from InventoryStock s
            where s.location.id = :locationId
              and s.deletedAt is null
            """)
    BigDecimal sumOnHandByLocation(@Param("locationId") UUID locationId);

    @Query("""
            select s from InventoryStock s
            join fetch s.location l
            join fetch l.zone z
            where s.warehouse.id = :warehouseId
              and s.product.id = :productId
              and s.deletedAt is null
              and s.quantityOnHand > 0
            """)
    List<InventoryStock> findOnHandByWarehouseAndProduct(
            @Param("warehouseId") UUID warehouseId,
            @Param("productId") UUID productId
    );

    @Query("""
            select s from InventoryStock s
            where s.warehouse.id = :warehouseId
              and s.location.id = :locationId
              and s.product.id = :productId
              and ((:batchId is null and s.batch is null) or s.batch.id = :batchId)
              and s.deletedAt is null
            """)
    Optional<InventoryStock> findBucket(
            @Param("warehouseId") UUID warehouseId,
            @Param("locationId") UUID locationId,
            @Param("productId") UUID productId,
            @Param("batchId") UUID batchId
    );
}
