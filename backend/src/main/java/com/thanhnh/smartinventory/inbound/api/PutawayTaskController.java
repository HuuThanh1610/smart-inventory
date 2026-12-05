package com.thanhnh.smartinventory.inbound.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.common.api.PageResponse;
import com.thanhnh.smartinventory.common.security.AuthenticatedUser;
import com.thanhnh.smartinventory.inbound.domain.PutawayTaskStatus;
import com.thanhnh.smartinventory.inbound.dto.ConfirmPutawayRequest;
import com.thanhnh.smartinventory.inbound.dto.PutawayTaskResponse;
import com.thanhnh.smartinventory.inbound.service.PutawayTaskService;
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
@RequestMapping("/api/v1/putaway-tasks")
public class PutawayTaskController {

    private final PutawayTaskService putawayTaskService;

    public PutawayTaskController(PutawayTaskService putawayTaskService) {
        this.putawayTaskService = putawayTaskService;
    }

    @GetMapping
    public ApiResponse<PageResponse<PutawayTaskResponse>> search(
            @RequestParam(required = false) PutawayTaskStatus status,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return ApiResponse.ok(putawayTaskService.search(status, keyword, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<PutawayTaskResponse> get(@PathVariable UUID id) {
        return ApiResponse.ok(putawayTaskService.get(id));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ApiResponse<PutawayTaskResponse> confirm(
            @PathVariable UUID id,
            @RequestBody(required = false) ConfirmPutawayRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        ConfirmPutawayRequest body = request == null ? new ConfirmPutawayRequest(null) : request;
        return ApiResponse.ok("Put-away completed", putawayTaskService.confirm(id, body, idempotencyKey, user));
    }
}
