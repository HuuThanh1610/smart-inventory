package com.thanhnh.smartinventory.outbound.repository;

import com.thanhnh.smartinventory.outbound.domain.SalesChannel;
import com.thanhnh.smartinventory.outbound.domain.SalesOrder;
import com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, UUID> {

    boolean existsBySoNumber(String soNumber);

    @Query("""
            select so.channel, count(so)
            from SalesOrder so
            where so.warehouse.id = :warehouseId
              and so.deletedAt is null
              and so.status <> com.thanhnh.smartinventory.outbound.domain.SalesOrderStatus.CANCELLED
              and so.createdAt >= :from
              and so.createdAt < :to
            group by so.channel
            """)
    List<Object[]> countByChannelSince(
            @Param("warehouseId") UUID warehouseId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @EntityGraph(attributePaths = {
            "warehouse",
            "items",
            "items.product",
            "pickList",
            "packOrder",
            "shipment",
            "shipment.packOrder"
    })
    Optional<SalesOrder> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select so from SalesOrder so
            where so.id = :id
              and so.warehouse.id = :warehouseId
              and so.deletedAt is null
            """)
    Optional<SalesOrder> lockByIdAndWarehouseId(
            @Param("id") UUID id,
            @Param("warehouseId") UUID warehouseId
    );

    @EntityGraph(attributePaths = {"warehouse"})
    @Query("""
            select so from SalesOrder so
            where so.warehouse.id = :warehouseId
              and so.deletedAt is null
              and (:status is null or so.status = :status)
              and (:channel is null or so.channel = :channel)
              and (:keyword = ''
                   or lower(so.soNumber) like concat('%', lower(:keyword), '%')
                   or lower(so.customerName) like concat('%', lower(:keyword), '%'))
            """)
    Page<SalesOrder> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("status") SalesOrderStatus status,
            @Param("channel") SalesChannel channel,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
