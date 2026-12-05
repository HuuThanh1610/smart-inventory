package com.thanhnh.smartinventory.product.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.product.domain.TrackingType;
import com.thanhnh.smartinventory.product.dto.ProductRequest;
import com.thanhnh.smartinventory.product.dto.ProductResponse;
import com.thanhnh.smartinventory.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ProductResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sku,
            @RequestParam(required = false) String barcode,
            @RequestParam(required = false) TrackingType trackingType,
            @PageableDefault(size = 20, sort = "sku") Pageable pageable
    ) {
        return ApiResponse.ok(productService.search(keyword, sku, barcode, trackingType, pageable));
    }

    @GetMapping("/{productId}")
    public ApiResponse<ProductResponse> get(@PathVariable UUID productId) {
        return ApiResponse.ok(productService.get(productId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok("Product created", productService.create(request));
    }

    @PutMapping("/{productId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<ProductResponse> update(
            @PathVariable UUID productId,
            @Valid @RequestBody ProductRequest request
    ) {
        return ApiResponse.ok("Product updated", productService.update(productId, request));
    }

    @DeleteMapping("/{productId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<Void> delete(@PathVariable UUID productId) {
        productService.delete(productId);
        return ApiResponse.okMessage("Product deleted");
    }
}
