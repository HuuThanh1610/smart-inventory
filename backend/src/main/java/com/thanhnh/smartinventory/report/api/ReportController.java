package com.thanhnh.smartinventory.report.api;

import com.thanhnh.smartinventory.report.service.ReportExportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportExportService reportExportService;

    public ReportController(ReportExportService reportExportService) {
        this.reportExportService = reportExportService;
    }

    @GetMapping("/inventory-stocks/export")
    public ResponseEntity<byte[]> inventoryStocks(@RequestParam(defaultValue = "xlsx") String format) {
        return reportExportService.inventoryStocks(format);
    }

    @GetMapping("/stock-movements/export")
    public ResponseEntity<byte[]> stockMovements(
            @RequestParam(defaultValue = "xlsx") String format,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate
    ) {
        return reportExportService.stockMovements(format, fromDate, toDate);
    }

    @GetMapping("/dead-stock/export")
    public ResponseEntity<byte[]> deadStock(
            @RequestParam(defaultValue = "xlsx") String format,
            @RequestParam(required = false) Integer days
    ) {
        return reportExportService.deadStock(format, days);
    }
}
