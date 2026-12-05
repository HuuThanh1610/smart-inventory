package com.thanhnh.smartinventory.inventory.repository;

import com.thanhnh.smartinventory.inventory.domain.ReferenceType;
import com.thanhnh.smartinventory.inventory.domain.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    List<StockMovement> findByWarehouseIdAndReferenceTypeAndReferenceIdOrderByCreatedAtAsc(
            UUID warehouseId,
            ReferenceType referenceType,
            UUID referenceId
    );

    List<StockMovement> findByWarehouseIdOrderByCreatedAtDesc(UUID warehouseId);
}
