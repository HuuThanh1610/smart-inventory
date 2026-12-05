package com.thanhnh.smartinventory.inbound.repository;

import com.thanhnh.smartinventory.inbound.domain.PurchaseOrder;
import com.thanhnh.smartinventory.inbound.domain.PurchaseOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    boolean existsByPoNumber(String poNumber);

    @EntityGraph(attributePaths = {"items", "items.product", "warehouse"})
    Optional<PurchaseOrder> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @EntityGraph(attributePaths = {"warehouse"})
    @Query("""
            select po from PurchaseOrder po
            where po.warehouse.id = :warehouseId
              and po.deletedAt is null
              and (:status is null or po.status = :status)
              and (:keyword = '' or lower(po.poNumber) like concat('%', lower(:keyword), '%')
                   or lower(po.supplierName) like concat('%', lower(:keyword), '%'))
            """)
    Page<PurchaseOrder> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("keyword") String keyword,
            @Param("status") PurchaseOrderStatus status,
            Pageable pageable
    );
}
