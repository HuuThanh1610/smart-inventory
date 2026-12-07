package com.thanhnh.smartinventory.returns.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.returns.domain.ReturnReason;
import com.thanhnh.smartinventory.returns.domain.ReturnStatus;
import com.thanhnh.smartinventory.returns.dto.CreateReturnRequest;
import com.thanhnh.smartinventory.returns.dto.InspectReturnRequest;
import com.thanhnh.smartinventory.returns.dto.ReturnOrderResponse;
import com.thanhnh.smartinventory.returns.service.ReturnOrderService;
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
@RequestMapping("/api/v1/returns")
public class ReturnOrderController {

    private final ReturnOrderService returnOrderService;

    public ReturnOrderController(ReturnOrderService returnOrderService) {
        this.returnOrderService = returnOrderService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ReturnOrderResponse>> search(
            @RequestParam(required = false) ReturnStatus status,
            @RequestParam(required = false) ReturnReason reason,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ApiResponse.ok(returnOrderService.search(status, reason, keyword, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<ReturnOrderResponse> get(@PathVariable UUID id) {
        return ApiResponse.ok(returnOrderService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<ReturnOrderResponse> create(
            @Valid @RequestBody CreateReturnRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok("Return received", returnOrderService.create(request, idempotencyKey, user));
    }

    @PostMapping("/{id}/inspect")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<ReturnOrderResponse> inspect(
            @PathVariable UUID id,
            @Valid @RequestBody InspectReturnRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok("Return inspected", returnOrderService.inspect(id, request, idempotencyKey, user));
    }
}
