package com.thanhnh.smartinventory.outbound.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StartPackRequest(@NotNull UUID salesOrderId) {
}
