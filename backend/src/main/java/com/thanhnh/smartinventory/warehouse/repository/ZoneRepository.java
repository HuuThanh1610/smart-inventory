package com.thanhnh.smartinventory.warehouse.repository;

import com.thanhnh.smartinventory.warehouse.domain.Zone;
import com.thanhnh.smartinventory.warehouse.domain.ZoneType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ZoneRepository extends JpaRepository<Zone, UUID> {

    boolean existsByWarehouseIdAndCodeIgnoreCase(UUID warehouseId, String code);

    @EntityGraph(attributePaths = "warehouse")
    Optional<Zone> findByIdAndWarehouseId(UUID id, UUID warehouseId);

    @EntityGraph(attributePaths = "warehouse")
    @Query("""
            select z from Zone z
            where z.warehouse.id = :warehouseId
              and z.deletedAt is null
              and (:keyword = '' or lower(z.code) like concat('%', lower(:keyword), '%')
                   or lower(z.name) like concat('%', lower(:keyword), '%'))
              and (:type is null or z.type = :type)
            """)
    Page<Zone> search(
            @Param("warehouseId") UUID warehouseId,
            @Param("keyword") String keyword,
            @Param("type") ZoneType type,
            Pageable pageable
    );
}
