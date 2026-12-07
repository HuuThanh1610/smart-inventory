package com.thanhnh.smartinventory.dashboard.dto;

import com.thanhnh.smartinventory.outbound.domain.SalesChannel;

public record ChannelCountResponse(
        SalesChannel channel,
        long orderCount
) {
}
