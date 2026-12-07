package com.thanhnh.smartinventory.dashboard.service;

import com.thanhnh.smartinventory.audit.domain.CycleCountStatus;
import com.thanhnh.smartinventory.audit.repository.CycleCountSessionRepository;
import com.thanhnh.smartinventory.common.security.WarehouseAccessGuard;
import com.thanhnh.smartinventory.dashboard.dto.ChannelCountResponse;
import com.thanhnh.smartinventory.dashboard.dto.DailyFlowResponse;
import com.thanhnh.smartinventory.dashboard.dto.DashboardOverviewResponse;
import com.thanhnh.smartinventory.dashboard.dto.DeadStockItemResponse;
import com.thanhnh.smartinventory.dashboard.dto.PendingTasksResponse;
import com.thanhnh.smartinventory.dashboard.dto.TopMovingSkuResponse;
import com.thanhnh.smartinventory.inbound.domain.PutawayTaskStatus;
import com.thanhnh.smartinventory.inbound.repository.PutawayTaskRepository;
import com.thanhnh.smartinventory.inventory.domain.MovementType;
import com.thanhnh.smartinventory.inventory.repository.InventoryStockRepository;
import com.thanhnh.smartinventory.inventory.repository.StockMovementRepository;
import com.thanhnh.smartinventory.outbound.domain.PackOrderStatus;
import com.thanhnh.smartinventory.outbound.domain.PickListStatus;
import com.thanhnh.smartinventory.outbound.domain.SalesChannel;
import com.thanhnh.smartinventory.outbound.repository.PackOrderRepository;
import com.thanhnh.smartinventory.outbound.repository.PickListRepository;
import com.thanhnh.smartinventory.outbound.repository.SalesOrderRepository;
import com.thanhnh.smartinventory.returns.domain.ReturnStatus;
import com.thanhnh.smartinventory.returns.repository.ReturnOrderRepository;
import com.thanhnh.smartinventory.warehouse.repository.LocationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DashboardService {

    private final WarehouseAccessGuard warehouseAccessGuard;
    private final InventoryStockRepository inventoryStockRepository;
    private final StockMovementRepository stockMovementRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final PutawayTaskRepository putawayTaskRepository;
    private final PickListRepository pickListRepository;
    private final PackOrderRepository packOrderRepository;
    private final ReturnOrderRepository returnOrderRepository;
    private final CycleCountSessionRepository cycleCountSessionRepository;
    private final LocationRepository locationRepository;

    public DashboardService(
            WarehouseAccessGuard warehouseAccessGuard,
            InventoryStockRepository inventoryStockRepository,
            StockMovementRepository stockMovementRepository,
            SalesOrderRepository salesOrderRepository,
            PutawayTaskRepository putawayTaskRepository,
            PickListRepository pickListRepository,
            PackOrderRepository packOrderRepository,
            ReturnOrderRepository returnOrderRepository,
            CycleCountSessionRepository cycleCountSessionRepository,
            LocationRepository locationRepository
    ) {
        this.warehouseAccessGuard = warehouseAccessGuard;
        this.inventoryStockRepository = inventoryStockRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.salesOrderRepository = salesOrderRepository;
        this.putawayTaskRepository = putawayTaskRepository;
        this.pickListRepository = pickListRepository;
        this.packOrderRepository = packOrderRepository;
        this.returnOrderRepository = returnOrderRepository;
        this.cycleCountSessionRepository = cycleCountSessionRepository;
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public DashboardOverviewResponse overview(Integer days, Integer deadStockDays) {
        UUID warehouseId = warehouseAccessGuard.requireCurrentWarehouse();
        int window = sanitizeDays(days, 30);
        int deadWindow = sanitizeDays(deadStockDays, 30);
        Instant now = Instant.now();
        Instant from = now.minus(window, ChronoUnit.DAYS);
        Instant deadCutoff = now.minus(deadWindow, ChronoUnit.DAYS);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        List<Object[]> sums = inventoryStockRepository.sumQuantities(warehouseId);
        Object[] totals = sums.isEmpty() ? new Object[0] : sums.get(0);
        BigDecimal onHand = decimal(first(totals, 0));
        BigDecimal available = decimal(first(totals, 1));
        BigDecimal allocated = decimal(first(totals, 2));
        BigDecimal stored = decimal(inventoryStockRepository.sumStorageOnHand(warehouseId));
        BigDecimal capacity = decimal(locationRepository.sumStorageCapacity(warehouseId));
        BigDecimal utilization = capacity.compareTo(BigDecimal.ZERO) <= 0
                ? BigDecimal.ZERO
                : stored.multiply(BigDecimal.valueOf(100)).divide(capacity, 2, RoundingMode.HALF_UP);

        PendingTasksResponse pending = new PendingTasksResponse(
                putawayTaskRepository.countByWarehouseIdAndStatusAndDeletedAtIsNull(warehouseId, PutawayTaskStatus.PENDING),
                pickListRepository.countByWarehouseIdAndStatusAndDeletedAtIsNull(warehouseId, PickListStatus.PENDING),
                packOrderRepository.countByWarehouseIdAndStatusAndDeletedAtIsNull(warehouseId, PackOrderStatus.IN_PROGRESS),
                returnOrderRepository.countByWarehouseIdAndStatusAndDeletedAtIsNull(warehouseId, ReturnStatus.RECEIVED),
                cycleCountSessionRepository.countByWarehouseIdAndStatusAndDeletedAtIsNull(
                        warehouseId, CycleCountStatus.PENDING_APPROVAL)
        );

        Map<SalesChannel, Long> channelCounts = new EnumMap<>(SalesChannel.class);
        for (SalesChannel channel : SalesChannel.values()) {
            channelCounts.put(channel, 0L);
        }
        for (Object[] row : salesOrderRepository.countByChannelSince(warehouseId, from, now)) {
            channelCounts.put((SalesChannel) row[0], ((Number) row[1]).longValue());
        }
        List<ChannelCountResponse> ordersByChannel = channelCounts.entrySet().stream()
                .map(entry -> new ChannelCountResponse(entry.getKey(), entry.getValue()))
                .toList();

        Map<LocalDate, DailyFlowResponse> trend = new LinkedHashMap<>();
        for (int i = window - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            trend.put(date, new DailyFlowResponse(date, BigDecimal.ZERO, BigDecimal.ZERO));
        }
        for (Object[] row : stockMovementRepository.sumInboundOutboundByDay(warehouseId, from, now)) {
            LocalDate date = toLocalDate(row[0]);
            MovementType type = MovementType.valueOf(String.valueOf(row[1]));
            BigDecimal qty = decimal(row[2]);
            DailyFlowResponse current = trend.get(date);
            if (current == null) {
                continue;
            }
            if (type == MovementType.INBOUND_RECEIVE) {
                trend.put(date, new DailyFlowResponse(date, qty, current.outboundQty()));
            } else if (type == MovementType.SHIP) {
                trend.put(date, new DailyFlowResponse(date, current.inboundQty(), qty));
            }
        }

        List<TopMovingSkuResponse> topMoving = stockMovementRepository
                .topShippedSkus(warehouseId, from, now, PageRequest.of(0, 5))
                .stream()
                .map(row -> new TopMovingSkuResponse(
                        (UUID) row[0],
                        (String) row[1],
                        (String) row[2],
                        decimal(row[3])
                ))
                .toList();

        List<DeadStockItemResponse> deadStock = inventoryStockRepository
                .findDeadStock(warehouseId, deadCutoff, PageRequest.of(0, 10))
                .stream()
                .map(row -> new DeadStockItemResponse(
                        (UUID) row[0],
                        (String) row[1],
                        (String) row[2],
                        decimal(row[3]),
                        (Instant) row[4]
                ))
                .toList();

        return new DashboardOverviewResponse(
                inventoryStockRepository.countSkusInStock(warehouseId),
                onHand,
                available,
                allocated,
                inventoryStockRepository.findLowStockItems(warehouseId).size(),
                inventoryStockRepository.findExpiringBatchRows(warehouseId, today.plusDays(30)).size(),
                utilization,
                pending,
                ordersByChannel,
                new ArrayList<>(trend.values()),
                topMoving,
                deadStock
        );
    }

    private int sanitizeDays(Integer days, int fallback) {
        if (days == null || days <= 0) {
            return fallback;
        }
        return Math.min(days, 365);
    }

    private Object first(Object[] row, int index) {
        if (row == null) {
            return BigDecimal.ZERO;
        }
        if (row.length == 1 && row[0] instanceof Object[] nested) {
            return nested.length > index ? nested[index] : BigDecimal.ZERO;
        }
        return row.length > index ? row[index] : BigDecimal.ZERO;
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

    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate date) {
            return date;
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate();
        }
        if (value instanceof Instant instant) {
            return instant.atZone(ZoneOffset.UTC).toLocalDate();
        }
        return LocalDate.parse(value.toString());
    }
}
