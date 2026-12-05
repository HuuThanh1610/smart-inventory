package com.thanhnh.smartinventory.product.service;

import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.exception.DuplicateResourceException;
import com.thanhnh.smartinventory.common.exception.ResourceNotFoundException;
import com.thanhnh.smartinventory.product.domain.Product;
import com.thanhnh.smartinventory.product.domain.ProductStatus;
import com.thanhnh.smartinventory.product.domain.TrackingType;
import com.thanhnh.smartinventory.product.dto.ProductRequest;
import com.thanhnh.smartinventory.product.dto.ProductResponse;
import com.thanhnh.smartinventory.product.repository.ProductRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(
            String keyword,
            String sku,
            String barcode,
            TrackingType trackingType,
            Pageable pageable
    ) {
        return PageResponse.of(productRepository.search(
                blankToEmpty(keyword),
                blankToEmpty(sku),
                blankToEmpty(barcode),
                trackingType,
                pageable
        ).map(ProductResponse::from));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(UUID id) {
        return ProductResponse.from(getEntity(id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (productRepository.existsBySkuIgnoreCase(request.sku().trim())) {
            throw new DuplicateResourceException("SKU already exists");
        }
        if (productRepository.existsByBarcodeIgnoreCase(request.barcode().trim())) {
            throw new DuplicateResourceException("Barcode already exists");
        }
        Product product = new Product();
        apply(product, request);
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(UUID id, ProductRequest request) {
        Product product = getEntity(id);
        productRepository.findBySkuIgnoreCase(request.sku().trim())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("SKU already exists");
                });
        productRepository.findByBarcodeIgnoreCase(request.barcode().trim())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Barcode already exists");
                });
        apply(product, request);
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(UUID id) {
        Product product = getEntity(id);
        product.markDeleted();
    }

    private Product getEntity(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private void apply(Product product, ProductRequest request) {
        product.setSku(request.sku().trim().toUpperCase());
        product.setBarcode(request.barcode().trim());
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setUnitOfMeasure(request.unitOfMeasure().trim().toUpperCase());
        product.setTrackingType(request.trackingType());
        product.setMinStockLevel(request.minStockLevel() == null ? BigDecimal.ZERO : request.minStockLevel());
        product.setStatus(request.status() == null ? ProductStatus.ACTIVE : request.status());
    }

    private String blankToEmpty(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim();
    }
}
