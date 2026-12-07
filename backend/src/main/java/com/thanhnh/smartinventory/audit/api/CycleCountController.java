package com.thanhnh.smartinventory.audit.api;

import com.thanhnh.smartinventory.audit.domain.CycleCountStatus;
import com.thanhnh.smartinventory.audit.dto.CreateCycleCountRequest;
import com.thanhnh.smartinventory.audit.dto.CycleCountSessionResponse;
import com.thanhnh.smartinventory.audit.dto.RejectCycleCountRequest;
import com.thanhnh.smartinventory.audit.dto.SubmitCycleCountRequest;
import com.thanhnh.smartinventory.audit.service.CycleCountService;
import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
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
@RequestMapping("/api/v1/cycle-counts")
public class CycleCountController {

    private final CycleCountService cycleCountService;

    public CycleCountController(CycleCountService cycleCountService) {
        this.cycleCountService = cycleCountService;
    }

    @GetMapping
    public ApiResponse<PageResponse<CycleCountSessionResponse>> search(
            @RequestParam(required = false) CycleCountStatus status,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ApiResponse.ok(cycleCountService.search(status, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<CycleCountSessionResponse> get(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok(cycleCountService.get(id, user));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<CycleCountSessionResponse> create(
            @Valid @RequestBody CreateCycleCountRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok("Cycle count created", cycleCountService.create(request, user));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<CycleCountSessionResponse> submit(
            @PathVariable UUID id,
            @Valid @RequestBody SubmitCycleCountRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok("Cycle count submitted", cycleCountService.submit(id, request, user));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<CycleCountSessionResponse> approve(
            @PathVariable UUID id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ApiResponse.ok("Cycle count approved", cycleCountService.approve(id, idempotencyKey, user));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ApiResponse<CycleCountSessionResponse> reject(
            @PathVariable UUID id,
            @RequestBody(required = false) RejectCycleCountRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        RejectCycleCountRequest body = request == null ? new RejectCycleCountRequest(false) : request;
        return ApiResponse.ok("Cycle count rejected", cycleCountService.reject(id, body, user));
    }
}
