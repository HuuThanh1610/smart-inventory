package com.thanhnh.smartinventory.transfer.repository;

import com.thanhnh.smartinventory.transfer.domain.StockTransfer;
import com.thanhnh.smartinventory.transfer.domain.TransferStatus;
import com.thanhnh.smartinventory.transfer.domain.TransferType;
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

public interface StockTransferRepository extends JpaRepository<StockTransfer, UUID> {

    boolean existsByTransferNumber(String transferNumber);

    @EntityGraph(attributePaths = {
            "fromWarehouse", "toWarehouse", "items", "items.product", "items.batch",
            "items.fromLocation", "items.toLocation"
    })
    @Query("""
            select t from StockTransfer t
            where t.id = :id
              and t.deletedAt is null
              and (t.fromWarehouse.id = :warehouseId or t.toWarehouse.id = :warehouseId)
            """)
    Optional<StockTransfer> findVisibleById(
            @Param("id") UUID id,
            @Param("warehouseId") UUID warehouseId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select t from StockTransfer t
            where t.id = :id
              and t.deletedAt is null
              and (t.fromWarehouse.id = :warehouseId or t.toWarehouse.id = :warehouseId)
            """)
    Optional<StockTransfer> lockVisibleById(
            @Param("id") UUID id,
            @Param("warehouseId") UUID warehouseId
    );

    @EntityGraph(attributePaths = {"fromWarehouse", "toWarehouse"})
    @Query("""
            select t from StockTransfer t
            where t.deletedAt is null
              and (t.fromWarehouse.id = :warehouseId or t.toWarehouse.id = :warehouseId)
              and (:status is null or t.status = :status)
              and (:transferType is null or t.transferType = :transferType)
              and (:keyword = ''
                   or lower(t.transferNumber) like concat('%', lower(:keyword), '%')
                   or lower(t.fromWarehouse.code) like concat('%', lower(:keyword), '%')
                   or lower(t.toWarehouse.code) like concat('%', lower(:keyword), '%'))
            """)
    Page<StockTransfer> searchVisible(
            @Param("warehouseId") UUID warehouseId,
            @Param("status") TransferStatus status,
            @Param("transferType") TransferType transferType,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
