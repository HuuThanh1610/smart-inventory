package com.thanhnh.smartinventory.warehouse.repository;

import com.thanhnh.smartinventory.warehouse.domain.Location;
import com.thanhnh.smartinventory.warehouse.domain.LocationStatus;
import com.thanhnh.smartinventory.warehouse.domain.ZoneType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LocationRepository extends JpaRepository<Location, UUID> {

    boolean existsByWarehouseIdAndCodeIgnoreCase(UUID warehouseId, String code);

    @EntityGraph(attributePaths = {"zone", "warehouse"})
    Optional<Location> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @EntityGraph(attributePaths = {"zone", "warehouse"})
    @Query("""
            select l from Location l
            where l.warehouse.id = :warehouseId
              and l.deletedAt is null
              and (:zoneId is null or l.zone.id = :zoneId)
              and (:keyword = '' or lower(l.code) like concat('%', lower(:keyword), '%'))
              and (:status is null or l.status = :status)
            """)
    Page<Location> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("zoneId") UUID zoneId,
            @Param("keyword") String keyword,
            @Param("status") LocationStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"zone", "warehouse"})
    @Query("""
            select l from Location l
            where l.warehouse.id = :warehouseId
              and l.deletedAt is null
              and l.zone.type = :zoneType
              and l.status = :status
            order by l.aisle, l.rack, l.shelf, l.bin, l.code
            """)
    List<Location> findStorageAvailable(
            @Param("warehouseId") UUID warehouseId,
            @Param("zoneType") ZoneType zoneType,
            @Param("status") LocationStatus status
    );

    @Query("""
            select coalesce(sum(l.maxCapacity), 0)
            from Location l
            join l.zone z
            where l.warehouse.id = :warehouseId
              and l.deletedAt is null
              and z.type = com.thanhnh.smartinventory.warehouse.domain.ZoneType.STORAGE
              and l.maxCapacity is not null
              and l.maxCapacity > 0
            """)
    BigDecimal sumStorageCapacity(@Param("warehouseId") UUID warehouseId);
}
