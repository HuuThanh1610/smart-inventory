package com.thanhnh.smartinventory.inbound.repository;

import com.thanhnh.smartinventory.inbound.domain.GoodsReceipt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface GoodsReceiptRepository extends JpaRepository<GoodsReceipt, UUID> {

    boolean existsByGrnNumber(String grnNumber);

    @EntityGraph(attributePaths = {
            "items", "items.product", "items.batch", "items.purchaseOrderItem",
            "purchaseOrder", "receivingLocation", "warehouse"
    })
    Optional<GoodsReceipt> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @EntityGraph(attributePaths = {"purchaseOrder", "receivingLocation", "warehouse"})
    @Query("""
            select g from GoodsReceipt g
            where g.warehouse.id = :warehouseId
              and g.deletedAt is null
              and (:keyword = '' or lower(g.grnNumber) like concat('%', lower(:keyword), '%')
                   or lower(g.purchaseOrder.poNumber) like concat('%', lower(:keyword), '%'))
            """)
    Page<GoodsReceipt> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
