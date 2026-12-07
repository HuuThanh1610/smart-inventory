package com.thanhnh.smartinventory.report.service;

import com.thanhnh.smartinventory.common.exception.BadRequestException;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.dashboard.dto.DeadStockItemResponse;
import com.thanhnh.smartinventory.inventory.domain.InventoryStock;
import com.thanhnh.smartinventory.inventory.domain.StockMovement;
import com.thanhnh.smartinventory.inventory.repository.InventoryStockRepository;
import com.thanhnh.smartinventory.inventory.repository.StockMovementRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ReportExportService {

    private static final Pageable ALL = PageRequest.of(0, 10_000);
    private static final DateTimeFormatter FILE_DAY = DateTimeFormatter.BASIC_ISO_DATE;

    private final WarehouseAccessGuard warehouseAccessGuard;
    private final InventoryStockRepository inventoryStockRepository;
    private final StockMovementRepository stockMovementRepository;

    public ReportExportService(
            WarehouseAccessGuard warehouseAccessGuard,
            InventoryStockRepository inventoryStockRepository,
            StockMovementRepository stockMovementRepository
    ) {
        this.warehouseAccessGuard = warehouseAccessGuard;
        this.inventoryStockRepository = inventoryStockRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> inventoryStocks(String format) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {
                "SKU", "Ten san pham", "Zone", "Vi tri", "Ma lo", "HSD", "Ton thuc te", "Dang giu", "Kha dung"
        });
        inventoryStockRepository.searchStocks(warehouseId, "", null, null, "", false, ALL)
                .forEach(stock -> rows.add(toStockRow(stock)));
        return file("inventory-stocks", format, rows);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> stockMovements(String format, Instant fromDate, Instant toDate) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        Instant from = fromDate == null ? Instant.EPOCH : fromDate;
        Instant to = toDate == null ? Instant.now() : toDate;
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {
                "Thoi gian", "Loai giao dich", "SKU", "Ma lo", "Tu vi tri", "Den vi tri", "So luong", "Chung tu", "Ghi chu"
        });
        stockMovementRepository.search(warehouseId, null, null, null, from, to, ALL)
                .forEach(movement -> rows.add(toMovementRow(movement)));
        return file("stock-movements", format, rows);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> deadStock(String format, Integer days) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        int window = days == null || days <= 0 ? 30 : Math.min(days, 365);
        Instant cutoff = Instant.now().minus(window, ChronoUnit.DAYS);
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] { "SKU", "Ten san pham", "Ton thuc te", "Lan xuat cuoi" });
        inventoryStockRepository.findDeadStock(warehouseId, cutoff, PageRequest.of(0, 500)).forEach(row -> {
            DeadStockItemResponse item = new DeadStockItemResponse(
                    (UUID) row[0],
                    (String) row[1],
                    (String) row[2],
                    decimal(row[3]),
                    (Instant) row[4]
            );
            rows.add(new String[] {
                    item.sku(),
                    item.productName(),
                    item.totalOnHand().toPlainString(),
                    item.lastShippedAt() == null ? "" : item.lastShippedAt().toString()
            });
        });
        return file("dead-stock", format, rows);
    }

    private String[] toStockRow(InventoryStock stock) {
        return new String[] {
                stock.getProduct().getSku(),
                stock.getProduct().getName(),
                stock.getLocation().getZone().getCode(),
                stock.getLocation().getCode(),
                stock.getBatch() == null ? "" : stock.getBatch().getBatchNumber(),
                stock.getBatch() == null || stock.getBatch().getExpiryDate() == null
                        ? ""
                        : stock.getBatch().getExpiryDate().toString(),
                stock.getQuantityOnHand().toPlainString(),
                stock.getQuantityAllocated().toPlainString(),
                stock.getQuantityAvailable().toPlainString()
        };
    }

    private String[] toMovementRow(StockMovement movement) {
        return new String[] {
                movement.getCreatedAt().toString(),
                movement.getMovementType().name(),
                movement.getProduct().getSku(),
                movement.getBatch() == null ? "" : movement.getBatch().getBatchNumber(),
                movement.getFromLocation() == null ? "" : movement.getFromLocation().getCode(),
                movement.getToLocation() == null ? "" : movement.getToLocation().getCode(),
                movement.getQuantity().toPlainString(),
                movement.getReferenceType().name() + ":" + movement.getReferenceId(),
                movement.getNote() == null ? "" : movement.getNote()
        };
    }

    private ResponseEntity<byte[]> file(String stem, String format, List<String[]> rows) {
        String resolved = format == null ? "xlsx" : format.trim().toLowerCase();
        String stamp = FILE_DAY.format(LocalDate.now(ZoneOffset.UTC));
        try {
            if ("csv".equals(resolved)) {
                byte[] body = toCsv(rows);
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, attachment(stem + "-" + stamp + ".csv"))
                        .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                        .body(body);
            }
            if ("xlsx".equals(resolved)) {
                byte[] body = toXlsx(rows);
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, attachment(stem + "-" + stamp + ".xlsx"))
                        .contentType(MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                        .body(body);
            }
            throw new BadRequestException("format must be xlsx or csv");
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to build export file", ex);
        }
    }

    private byte[] toCsv(List<String[]> rows) {
        StringBuilder builder = new StringBuilder();
        builder.append('\uFEFF');
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                if (i > 0) {
                    builder.append(',');
                }
                builder.append(csv(row[i]));
            }
            builder.append('\n');
        }
        return builder.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] toXlsx(List<String[]> rows) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Report");
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r);
                String[] values = rows.get(r);
                for (int c = 0; c < values.length; c++) {
                    row.createCell(c).setCellValue(values[c] == null ? "" : values[c]);
                }
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private String csv(String value) {
        String raw = value == null ? "" : value;
        if (raw.contains(",") || raw.contains("\"") || raw.contains("\n")) {
            return "\"" + raw.replace("\"", "\"\"") + "\"";
        }
        return raw;
    }

    private String attachment(String filename) {
        return ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build().toString();
    }

    private BigDecimal decimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return new BigDecimal(value.toString());
    }
}
