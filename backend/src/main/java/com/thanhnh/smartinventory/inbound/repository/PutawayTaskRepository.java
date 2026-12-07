package com.thanhnh.smartinventory.inbound.repository;

import com.thanhnh.smartinventory.inbound.domain.PutawayTask;
import com.thanhnh.smartinventory.inbound.domain.PutawayTaskStatus;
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

public interface PutawayTaskRepository extends JpaRepository<PutawayTask, UUID> {

    @EntityGraph(attributePaths = {
            "product", "batch", "fromLocation", "suggestedLocation", "actualLocation", "goodsReceipt", "warehouse"
    })
    Optional<PutawayTask> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PutawayTask t where t.id = :id and t.warehouse.id = :warehouseId")
    Optional<PutawayTask> lockByIdAndWarehouseId(@Param("id") UUID id, @Param("warehouseId") UUID warehouseId);

    long countByWarehouseIdAndStatusAndDeletedAtIsNull(UUID warehouseId, PutawayTaskStatus status);

    @EntityGraph(attributePaths = {
            "product", "batch", "fromLocation", "suggestedLocation", "actualLocation", "goodsReceipt"
    })
    @Query("""
            select t from PutawayTask t
            where t.warehouse.id = :warehouseId
              and t.deletedAt is null
              and (:status is null or t.status = :status)
              and (:keyword = '' or lower(t.product.sku) like concat('%', lower(:keyword), '%')
                   or lower(t.product.name) like concat('%', lower(:keyword), '%'))
            """)
    Page<PutawayTask> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("status") PutawayTaskStatus status,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
