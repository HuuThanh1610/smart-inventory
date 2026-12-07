package com.thanhnh.smartinventory.audit.dto;

public record RejectCycleCountRequest(Boolean reopen) {
    public boolean shouldReopen() {
        return Boolean.TRUE.equals(reopen);
    }
}
