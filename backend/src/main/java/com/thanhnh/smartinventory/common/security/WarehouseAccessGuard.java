package com.thanhnh.smartinventory.common.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Component
public class WarehouseAccessGuard {

    public UUID requireWarehouse(UUID warehouseId) {
        AuthenticatedUser user = WarehouseContext.currentUser()
                .orElseThrow(() -> new AccessDeniedException("Unauthenticated"));
        if (!user.canAccessWarehouse(warehouseId)) {
            throw new AccessDeniedException("You are not allowed to access this warehouse");
        }
        return warehouseId;
    }

    public UUID requireCurrentWarehouse() {
        UUID headerId = readHeaderWarehouseId();
        if (headerId == null) {
            throw new AccessDeniedException("X-Warehouse-Id is required");
        }
        return requireWarehouse(headerId);
    }

    public UUID requireHeaderOrPath(UUID pathWarehouseId) {
        UUID headerId = readHeaderWarehouseId();
        if (headerId != null && pathWarehouseId != null && !headerId.equals(pathWarehouseId)) {
            throw new AccessDeniedException("X-Warehouse-Id does not match the requested warehouse");
        }
        UUID target = pathWarehouseId != null ? pathWarehouseId : headerId;
        if (target == null) {
            throw new AccessDeniedException("Warehouse context is required");
        }
        return requireWarehouse(target);
    }

    public UUID readHeaderWarehouseId() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return null;
        }
        String raw = servletAttributes.getRequest().getHeader(WarehouseContext.WAREHOUSE_HEADER);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Invalid X-Warehouse-Id header");
        }
    }
}
