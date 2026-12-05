package com.thanhnh.smartinventory.inbound.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.inbound.dto.GoodsReceiptRequest;
import com.thanhnh.smartinventory.inbound.dto.GoodsReceiptResponse;
import com.thanhnh.smartinventory.inbound.service.GoodsReceiptService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/goods-receipts")
public class GoodsReceiptController {

    private final GoodsReceiptService goodsReceiptService;

    public GoodsReceiptController(GoodsReceiptService goodsReceiptService) {
        this.goodsReceiptService = goodsReceiptService;
    }

    @GetMapping
    public ApiResponse<PageResponse<GoodsReceiptResponse>> search(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20, sort = "receivedAt") Pageable pageable
    ) {
        return ApiResponse.ok(goodsReceiptService.search(keyword, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<GoodsReceiptResponse> get(@PathVariable UUID id) {
        return ApiResponse.ok(goodsReceiptService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<GoodsReceiptResponse> receive(
            @Valid @RequestBody GoodsReceiptRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok("Goods received", goodsReceiptService.receive(request, idempotencyKey, user));
    }
}
