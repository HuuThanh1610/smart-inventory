package com.thanhnh.smartinventory.product.repository;

import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.product.domain.TrackingType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsByBarcodeIgnoreCase(String barcode);

    Optional<Product> findBySkuIgnoreCase(String sku);

    Optional<Product> findByBarcodeIgnoreCase(String barcode);

    @Query("""
            select p from Product p
            where p.deletedAt is null
              and (:keyword = ''
                   or lower(p.sku) like concat('%', lower(:keyword), '%')
                   or lower(p.barcode) like concat('%', lower(:keyword), '%')
                   or lower(p.name) like concat('%', lower(:keyword), '%'))
              and (:sku = '' or lower(p.sku) = lower(:sku))
              and (:barcode = '' or lower(p.barcode) = lower(:barcode))
              and (:trackingType is null or p.trackingType = :trackingType)
            """)
    Page<Product> search(
            @Param("keyword") String keyword,
            @Param("sku") String sku,
            @Param("barcode") String barcode,
            @Param("trackingType") TrackingType trackingType,
            Pageable pageable
    );
}
