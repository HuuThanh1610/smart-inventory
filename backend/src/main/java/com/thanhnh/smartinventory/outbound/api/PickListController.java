package com.thanhnh.smartinventory.outbound.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.outbound.domain.PickListStatus;
import com.thanhnh.smartinventory.outbound.dto.CompletePickRequest;
import com.thanhnh.smartinventory.outbound.dto.PickListResponse;
import com.thanhnh.smartinventory.outbound.service.PickListService;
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
@RequestMapping("/api/v1/pick-lists")
public class PickListController {

    private final PickListService pickListService;

    public PickListController(PickListService pickListService) {
        this.pickListService = pickListService;
    }

    @GetMapping
    public ApiResponse<PageResponse<PickListResponse>> search(
            @RequestParam(required = false) PickListStatus status,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ApiResponse.ok(pickListService.search(status, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<PickListResponse> get(@PathVariable UUID id) {
        return ApiResponse.ok(pickListService.get(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<PickListResponse> complete(
            @PathVariable UUID id,
            @RequestBody(required = false) CompletePickRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        CompletePickRequest body = request == null ? new CompletePickRequest(null) : request;
        return ApiResponse.ok("Pick list completed", pickListService.complete(id, body, idempotencyKey, user));
    }
}
