package com.thanhnh.smartinventory.outbound;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OutboundFlowTest {

    private static final UUID HCM = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID HN = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID HCM_STORAGE_A = UUID.fromString("66666666-6666-6666-6666-666666666662");
    private static final UUID HCM_STORAGE_B = UUID.fromString("66666666-6666-6666-6666-666666666663");
    private static final UUID HCM_PACKING = UUID.fromString("66666666-6666-6666-6666-666666666664");
    private static final UUID BOTTLE = UUID.fromString("77777777-7777-7777-7777-777777777771");
    private static final UUID CARTON = UUID.fromString("77777777-7777-7777-7777-777777777772");
    private static final UUID SCANNER = UUID.fromString("77777777-7777-7777-7777-777777777773");
    private static final UUID BATCH_EARLY = UUID.fromString("88888888-8888-8888-8888-888888888811");
    private static final UUID BATCH_LATE = UUID.fromString("88888888-8888-8888-8888-888888888812");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String adminToken;
    private String managerToken;

    @BeforeAll
    void login() throws Exception {
        adminToken = token("admin", "Admin@123");
        managerToken = token("manager_hcm", "Manager@123");
    }

    @Test
    void fullOutboundFlowUsesFefoThenPickPackAndShip() throws Exception {
        clearProductStock(CARTON);
        jdbcTemplate.update("delete from stock_movements where batch_id in (?, ?)", BATCH_EARLY, BATCH_LATE);
        jdbcTemplate.update("delete from pick_tasks where batch_id in (?, ?)", BATCH_EARLY, BATCH_LATE);
        jdbcTemplate.update("delete from cycle_count_items where batch_id in (?, ?)", BATCH_EARLY, BATCH_LATE);
        jdbcTemplate.update("delete from return_order_items where batch_id in (?, ?)", BATCH_EARLY, BATCH_LATE);
        jdbcTemplate.update("delete from batches where id in (?, ?)", BATCH_EARLY, BATCH_LATE);
        jdbcTemplate.update(
                """
                insert into batches (id, product_id, batch_number, expiry_date, created_at, created_by, updated_by)
                values (?, ?, 'BATCH-FEFO-EARLY', ?, now() - interval '2 day', 'test', 'test')
                """,
                BATCH_EARLY,
                CARTON,
                LocalDate.now().plusDays(10)
        );
        jdbcTemplate.update(
                """
                insert into batches (id, product_id, batch_number, expiry_date, created_at, created_by, updated_by)
                values (?, ?, 'BATCH-FEFO-LATE', ?, now() - interval '1 day', 'test', 'test')
                """,
                BATCH_LATE,
                CARTON,
                LocalDate.now().plusDays(40)
        );
        seedStock(HCM, HCM_STORAGE_A, CARTON, BATCH_LATE, 8);
        seedStock(HCM, HCM_STORAGE_B, CARTON, BATCH_EARLY, 8);

        JsonNode created = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/sales-orders", Map.of(
                "channel", "SHOPEE",
                "customerName", "Nguyen Van A",
                "customerPhone", "0900000001",
                "shippingAddress", "Q7, HCM",
                "items", List.of(Map.of("productId", CARTON.toString(), "orderedQty", 5))
        ), null));
        assertEquals("DRAFT", created.path("data").path("status").asText());
        String soId = created.path("data").path("id").asText();

        JsonNode allocated = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/sales-orders/" + soId + "/confirm", null, null));
        assertEquals("ALLOCATED", allocated.path("data").path("status").asText());
        JsonNode pickList = allocated.path("data").path("pickList");
        assertEquals("PENDING", pickList.path("status").asText());
        assertEquals(1, pickList.path("tasks").size());
        assertEquals(BATCH_EARLY.toString(), pickList.path("tasks").get(0).path("batchId").asText());
        assertEquals(5.0, pickList.path("tasks").get(0).path("requiredQty").asDouble(), 0.001);
        String pickListId = pickList.path("id").asText();

        assertEquals(3.0, available(HCM, HCM_STORAGE_B, CARTON), 0.001);
        assertEquals(5.0, allocatedQty(HCM, HCM_STORAGE_B, CARTON), 0.001);
        assertEquals(8.0, available(HCM, HCM_STORAGE_A, CARTON), 0.001);

        String pickIdem = "pick-" + UUID.randomUUID();
        JsonNode picked = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/pick-lists/" + pickListId + "/complete", Map.of(), pickIdem));
        JsonNode pickedAgain = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/pick-lists/" + pickListId + "/complete", Map.of(), pickIdem));
        assertEquals("COMPLETED", picked.path("data").path("status").asText());
        assertEquals(picked.path("data").path("id").asText(), pickedAgain.path("data").path("id").asText());
        assertEquals(5.0, onHand(HCM, HCM_PACKING, CARTON), 0.001);
        assertEquals(5.0, allocatedQty(HCM, HCM_PACKING, CARTON), 0.001);
        assertEquals(3.0, onHand(HCM, HCM_STORAGE_B, CARTON), 0.001);

        JsonNode started = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/pack-orders/start",
                Map.of("salesOrderId", soId), null));
        String packId = started.path("data").path("id").asText();

        ResponseEntity<String> wrongSku = exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/pack-orders/" + packId + "/scan",
                Map.of("barcodeOrSku", "SKU-BOTTLE-500", "quantity", 1),
                null);
        assertEquals(HttpStatus.BAD_REQUEST, wrongSku.getStatusCode());
        assertEquals("Sản phẩm không thuộc đơn hàng này",
                objectMapper.readTree(wrongSku.getBody()).path("message").asText());

        ResponseEntity<String> overQty = exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/pack-orders/" + packId + "/scan",
                Map.of("barcodeOrSku", "SKU-CARTON-A4", "quantity", 6),
                null);
        assertEquals(HttpStatus.BAD_REQUEST, overQty.getStatusCode());
        assertEquals("Vượt quá số lượng cần đóng gói",
                objectMapper.readTree(overQty.getBody()).path("message").asText());

        JsonNode scanned = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/pack-orders/" + packId + "/scan",
                Map.of("barcodeOrSku", "8930000000002", "quantity", 5),
                null));
        assertTrue(scanned.path("data").path("fullyPacked").asBoolean());

        JsonNode packed = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/pack-orders/" + packId + "/complete", null, null));
        assertEquals("COMPLETED", packed.path("data").path("status").asText());
        assertEquals("PACKED", packed.path("data").path("salesOrderStatus").asText());

        String shipIdem = "ship-" + UUID.randomUUID();
        Map<String, Object> shipPayload = Map.of(
                "salesOrderId", soId,
                "carrier", "GHN",
                "trackingNumber", "GHN-TEST-001"
        );
        JsonNode shipped = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/shipments", shipPayload, shipIdem));
        JsonNode shippedAgain = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/shipments", shipPayload, shipIdem));
        assertEquals("SHIPPED", shipped.path("data").path("status").asText());
        assertEquals(shipped.path("data").path("id").asText(), shippedAgain.path("data").path("id").asText());
        assertEquals(0.0, onHand(HCM, HCM_PACKING, CARTON), 0.001);
        assertEquals(0.0, allocatedQty(HCM, HCM_PACKING, CARTON), 0.001);
        assertEquals(1, count(
                "select count(*) from stock_movements where movement_type = 'PICK' and reference_id = ?",
                UUID.fromString(picked.path("data").path("tasks").get(0).path("id").asText())
        ));
        assertEquals(1, count(
                "select count(*) from stock_movements where movement_type = 'SHIP' and reference_id = ?",
                UUID.fromString(shipped.path("data").path("id").asText())
        ));
        assertEquals("SHIPPED", body(exchange(adminToken, HCM, HttpMethod.GET,
                "/api/v1/sales-orders/" + soId, null, null)).path("data").path("status").asText());
    }

    @Test
    void confirmBeyondAvailableStockReturns400AndDoesNotDeduct() throws Exception {
        clearProductStock(BOTTLE);
        seedStock(HCM, HCM_STORAGE_A, BOTTLE, null, 3);

        JsonNode created = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/sales-orders", Map.of(
                "channel", "MANUAL",
                "customerName", "Overstock Customer",
                "items", List.of(Map.of("productId", BOTTLE.toString(), "orderedQty", 10))
        ), null));
        String soId = created.path("data").path("id").asText();

        ResponseEntity<String> failed = exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/sales-orders/" + soId + "/confirm", null, null);
        assertEquals(HttpStatus.BAD_REQUEST, failed.getStatusCode());
        assertTrue(objectMapper.readTree(failed.getBody()).path("message").asText().contains("SKU-BOTTLE-500"));
        assertEquals(3.0, available(HCM, HCM_STORAGE_A, BOTTLE), 0.001);
        assertEquals(0.0, allocatedQty(HCM, HCM_STORAGE_A, BOTTLE), 0.001);
        assertEquals("DRAFT", body(exchange(adminToken, HCM, HttpMethod.GET,
                "/api/v1/sales-orders/" + soId, null, null)).path("data").path("status").asText());
    }

    @Test
    void cancelAllocatedSalesOrderReleasesAvailability() throws Exception {
        clearProductStock(SCANNER);
        seedStock(HCM, HCM_STORAGE_A, SCANNER, null, 6);

        JsonNode created = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/sales-orders", Map.of(
                "channel", "TIKTOK",
                "customerName", "Cancel Customer",
                "items", List.of(Map.of("productId", SCANNER.toString(), "orderedQty", 2))
        ), null));
        String soId = created.path("data").path("id").asText();
        JsonNode allocated = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/sales-orders/" + soId + "/confirm", null, null));
        assertEquals("ALLOCATED", allocated.path("data").path("status").asText());
        assertEquals(4.0, available(HCM, HCM_STORAGE_A, SCANNER), 0.001);
        assertEquals(2.0, allocatedQty(HCM, HCM_STORAGE_A, SCANNER), 0.001);

        JsonNode cancelled = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/sales-orders/" + soId + "/cancel", null, null));
        assertEquals("CANCELLED", cancelled.path("data").path("status").asText());
        assertEquals(6.0, available(HCM, HCM_STORAGE_A, SCANNER), 0.001);
        assertEquals(0.0, allocatedQty(HCM, HCM_STORAGE_A, SCANNER), 0.001);
        assertEquals("CANCELLED", cancelled.path("data").path("pickList").path("status").asText());
    }

    @Test
    void managerCannotOperateOnHnWarehouse() throws Exception {
        ResponseEntity<String> forbidden = exchange(
                managerToken,
                HN,
                HttpMethod.GET,
                "/api/v1/sales-orders",
                null,
                null
        );
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());
        assertFalse(objectMapper.readTree(forbidden.getBody()).path("success").asBoolean());
    }

    private void clearProductStock(UUID productId) {
        jdbcTemplate.update("delete from inventory_stocks where product_id = ?", productId);
    }

    private void seedStock(UUID warehouseId, UUID locationId, UUID productId, UUID batchId, double qty) {
        jdbcTemplate.update(
                "delete from inventory_stocks where warehouse_id = ? and location_id = ? and product_id = ?",
                warehouseId,
                locationId,
                productId
        );
        jdbcTemplate.update(
                """
                insert into inventory_stocks (
                    warehouse_id, location_id, product_id, batch_id,
                    quantity_on_hand, quantity_allocated, quantity_available, version, created_by, updated_by
                ) values (?, ?, ?, ?, ?, 0, ?, 0, 'test', 'test')
                """,
                warehouseId,
                locationId,
                productId,
                batchId,
                qty,
                qty
        );
    }

    private double onHand(UUID warehouseId, UUID locationId, UUID productId) {
        Double value = jdbcTemplate.queryForObject(
                """
                select coalesce(sum(quantity_on_hand), 0)
                from inventory_stocks
                where warehouse_id = ? and location_id = ? and product_id = ?
                """,
                Double.class,
                warehouseId,
                locationId,
                productId
        );
        return value == null ? 0.0 : value;
    }

    private double available(UUID warehouseId, UUID locationId, UUID productId) {
        Double value = jdbcTemplate.queryForObject(
                """
                select coalesce(sum(quantity_available), 0)
                from inventory_stocks
                where warehouse_id = ? and location_id = ? and product_id = ?
                """,
                Double.class,
                warehouseId,
                locationId,
                productId
        );
        return value == null ? 0.0 : value;
    }

    private double allocatedQty(UUID warehouseId, UUID locationId, UUID productId) {
        Double value = jdbcTemplate.queryForObject(
                """
                select coalesce(sum(quantity_allocated), 0)
                from inventory_stocks
                where warehouse_id = ? and location_id = ? and product_id = ?
                """,
                Double.class,
                warehouseId,
                locationId,
                productId
        );
        return value == null ? 0.0 : value;
    }

    private String token(String username, String password) throws Exception {
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/auth/login",
                Map.of("username", username, "password", password),
                String.class
        );
        assertEquals(HttpStatus.OK, response.getStatusCode());
        return objectMapper.readTree(response.getBody()).path("data").path("accessToken").asText();
    }

    private ResponseEntity<String> exchange(
            String token,
            UUID warehouseId,
            HttpMethod method,
            String path,
            Object payload,
            String idempotencyKey
    ) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("X-Warehouse-Id", warehouseId.toString());
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (idempotencyKey != null) {
            headers.set("Idempotency-Key", idempotencyKey);
        }
        return restTemplate.exchange(path, method, new HttpEntity<>(payload, headers), String.class);
    }

    private JsonNode body(ResponseEntity<String> response) throws Exception {
        assertTrue(response.getStatusCode().is2xxSuccessful(), () -> response.getBody());
        return objectMapper.readTree(response.getBody());
    }

    private int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }
}
