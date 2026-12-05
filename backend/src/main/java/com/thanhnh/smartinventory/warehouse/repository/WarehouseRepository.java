package com.thanhnh.smartinventory.warehouse.repository;

import com.thanhnh.smartinventory.warehouse.domain.Warehouse;
import com.thanhnh.smartinventory.warehouse.domain.WarehouseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WarehouseRepository extends JpaRepository<Warehouse, UUID> {

    Optional<Warehouse> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    @Query("""
            select w from Warehouse w
            where w.deletedAt is null
            order by w.code
            """)
    List<Warehouse> findAllActive();

    @Query("""
            select w from Warehouse w
            where w.deletedAt is null
              and (:keyword = '' or lower(w.code) like concat('%', lower(:keyword), '%')
                   or lower(w.name) like concat('%', lower(:keyword), '%'))
              and (:status is null or w.status = :status)
            """)
    Page<Warehouse> search(
            @Param("keyword") String keyword,
            @Param("status") WarehouseStatus status,
            Pageable pageable
    );

    @Query("""
            select w from Warehouse w
            where w.deletedAt is null
              and w.id in :ids
              and (:keyword = '' or lower(w.code) like concat('%', lower(:keyword), '%')
                   or lower(w.name) like concat('%', lower(:keyword), '%'))
              and (:status is null or w.status = :status)
            """)
    Page<Warehouse> searchByIds(
            @Param("ids") Collection<UUID> ids,
            @Param("keyword") String keyword,
            @Param("status") WarehouseStatus status,
            Pageable pageable
    );
}
