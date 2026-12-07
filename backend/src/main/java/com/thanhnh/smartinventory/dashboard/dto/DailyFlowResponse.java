package com.thanhnh.smartinventory.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyFlowResponse(
        LocalDate date,
        BigDecimal inboundQty,
        BigDecimal outboundQty
) {
}
