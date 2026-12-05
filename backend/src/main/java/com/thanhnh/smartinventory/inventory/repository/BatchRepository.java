package com.thanhnh.smartinventory.inventory.repository;

import com.thanhnh.smartinventory.inventory.domain.Batch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BatchRepository extends JpaRepository<Batch, UUID> {

    Optional<Batch> findByProductIdAndBatchNumberIgnoreCase(UUID productId, String batchNumber);
}
