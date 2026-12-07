package com.thanhnh.smartinventory.outbound.repository;

import com.thanhnh.smartinventory.outbound.domain.Carrier;
import com.thanhnh.smartinventory.outbound.domain.Shipment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ShipmentRepository extends JpaRepository<Shipment, UUID> {

    boolean existsByShipmentNumber(String shipmentNumber);

    @EntityGraph(attributePaths = {"warehouse", "salesOrder", "packOrder"})
    @Query("""
            select s from Shipment s
            where s.warehouse.id = :warehouseId
              and s.deletedAt is null
              and (:carrier is null or s.carrier = :carrier)
              and (:keyword = ''
                   or lower(s.shipmentNumber) like concat('%', lower(:keyword), '%')
                   or lower(s.trackingNumber) like concat('%', lower(:keyword), '%')
                   or lower(s.salesOrder.soNumber) like concat('%', lower(:keyword), '%')
                   or lower(s.salesOrder.customerName) like concat('%', lower(:keyword), '%'))
            """)
    Page<Shipment> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("carrier") Carrier carrier,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
