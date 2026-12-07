package com.thanhnh.smartinventory.dashboard.api;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import com.thanhnh.smartinventory.dashboard.dto.DashboardOverviewResponse;
import com.thanhnh.smartinventory.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public ApiResponse<DashboardOverviewResponse> overview(
            @RequestParam(required = false) Integer days,
            @RequestParam(required = false) Integer deadStockDays
    ) {
        return ApiResponse.ok(dashboardService.overview(days, deadStockDays));
    }
}
