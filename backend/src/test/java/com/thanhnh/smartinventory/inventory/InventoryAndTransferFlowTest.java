package com.thanhnh.smartinventory.inventory;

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
class InventoryAndTransferFlowTest {

    private static final UUID HCM = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID HN = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID HCM_STORAGE_A = UUID.fromString("66666666-6666-6666-6666-666666666662");
    private static final UUID HCM_STORAGE_B = UUID.fromString("66666666-6666-6666-6666-666666666663");
    private static final UUID HN_STORAGE = UUID.fromString("66666666-6666-6666-6666-666666666672");
    private static final UUID BOTTLE = UUID.fromString("77777777-7777-7777-7777-777777777771");
    private static final UUID CARTON = UUID.fromString("77777777-7777-7777-7777-777777777772");
    private static final UUID SCANNER = UUID.fromString("77777777-7777-7777-7777-777777777773");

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
    void binToBinMovesStockWritesLedgerAndIsIdempotent() throws Exception {
        clearProductStock(BOTTLE);
        seedStock(HCM, HCM_STORAGE_A, BOTTLE, null, 40);

        Map<String, Object> payload = Map.of(
                "productId", BOTTLE.toString(),
                "fromLocationId", HCM_STORAGE_A.toString(),
                "toLocationId", HCM_STORAGE_B.toString(),
                "quantity", 15,
                "note", "Move bottles to next bin"
        );
        String idem = "b2b-" + UUID.randomUUID();
        JsonNode first = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/transfers/bin-to-bin", payload, idem));
        JsonNode second = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/transfers/bin-to-bin", payload, idem));

        assertTrue(first.path("success").asBoolean());
        assertEquals("COMPLETED", first.path("data").path("status").asText());
        assertEquals("BIN_TO_BIN", first.path("data").path("transferType").asText());
        assertEquals(first.path("data").path("id").asText(), second.path("data").path("id").asText());

        assertEquals(25.0, onHand(HCM, HCM_STORAGE_A, BOTTLE), 0.001);
        assertEquals(15.0, onHand(HCM, HCM_STORAGE_B, BOTTLE), 0.001);
        assertEquals(1, count(
                "select count(*) from stock_transfers where id = ?",
                UUID.fromString(first.path("data").path("id").asText())
        ));
        assertEquals(1, count(
                "select count(*) from stock_movements where movement_type = 'TRANSFER' and reference_id = ?",
                UUID.fromString(first.path("data").path("id").asText())
        ));
    }

    @Test
    void warehouseTransferShipsFromHcmReceivesInHnAndBlocksManagerReceive() throws Exception {
        clearProductStock(BOTTLE);
        seedStock(HCM, HCM_STORAGE_A, BOTTLE, null, 30);

        JsonNode created = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/transfers/warehouse", Map.of(
                "toWarehouseId", HN.toString(),
                "note", "Rebalance HCM to HN",
                "items", List.of(Map.of(
                        "productId", BOTTLE.toString(),
                        "fromLocationId", HCM_STORAGE_A.toString(),
                        "quantity", 12
                ))
        ), null));
        assertEquals("DRAFT", created.path("data").path("status").asText());
        String transferId = created.path("data").path("id").asText();
        String itemId = created.path("data").path("items").get(0).path("id").asText();

        String shipIdem = "ship-" + UUID.randomUUID();
        JsonNode shipped = body(exchange(
                adminToken, HCM, HttpMethod.POST, "/api/v1/transfers/" + transferId + "/ship", null, shipIdem));
        JsonNode shippedAgain = body(exchange(
                adminToken, HCM, HttpMethod.POST, "/api/v1/transfers/" + transferId + "/ship", null, shipIdem));
        assertEquals("IN_TRANSIT", shipped.path("data").path("status").asText());
        assertEquals(shipped.path("data").path("id").asText(), shippedAgain.path("data").path("id").asText());
        assertEquals(18.0, onHand(HCM, HCM_STORAGE_A, BOTTLE), 0.001);
        assertEquals(0.0, onHand(HN, HN_STORAGE, BOTTLE), 0.001);

        ResponseEntity<String> forbidden = exchange(
                managerToken,
                HN,
                HttpMethod.POST,
                "/api/v1/transfers/" + transferId + "/receive",
                Map.of("items", List.of(Map.of("itemId", itemId, "toLocationId", HN_STORAGE.toString()))),
                "recv-forbidden"
        );
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());
        assertFalse(objectMapper.readTree(forbidden.getBody()).path("success").asBoolean());

        String recvIdem = "recv-" + UUID.randomUUID();
        Map<String, Object> receivePayload = Map.of(
                "items", List.of(Map.of("itemId", itemId, "toLocationId", HN_STORAGE.toString()))
        );
        JsonNode received = body(exchange(
                adminToken, HN, HttpMethod.POST, "/api/v1/transfers/" + transferId + "/receive", receivePayload, recvIdem));
        JsonNode receivedAgain = body(exchange(
                adminToken, HN, HttpMethod.POST, "/api/v1/transfers/" + transferId + "/receive", receivePayload, recvIdem));
        assertEquals("COMPLETED", received.path("data").path("status").asText());
        assertEquals(received.path("data").path("id").asText(), receivedAgain.path("data").path("id").asText());
        assertEquals(18.0, onHand(HCM, HCM_STORAGE_A, BOTTLE), 0.001);
        assertEquals(12.0, onHand(HN, HN_STORAGE, BOTTLE), 0.001);
        assertEquals(2, count(
                "select count(*) from stock_movements where movement_type = 'TRANSFER' and reference_id = ?",
                UUID.fromString(transferId)
        ));
    }

    @Test
    void alertsReturnLowStockAndExpiringBatches() throws Exception {
        UUID nearExpiryBatch = UUID.fromString("88888888-8888-8888-8888-888888888801");
        jdbcTemplate.update("delete from inventory_stocks where product_id in (?, ?)", CARTON, SCANNER);
        jdbcTemplate.update("delete from batches where id = ?", nearExpiryBatch);
        jdbcTemplate.update(
                """
                insert into batches (id, product_id, batch_number, expiry_date, created_by, updated_by)
                values (?, ?, 'BATCH-EXP-001', ?, 'test', 'test')
                """,
                nearExpiryBatch,
                CARTON,
                LocalDate.now().plusDays(5)
        );
        seedStock(HCM, HCM_STORAGE_A, CARTON, nearExpiryBatch, 8);
        seedStock(HCM, HCM_STORAGE_A, SCANNER, null, 1);

        JsonNode alerts = body(exchange(adminToken, HCM, HttpMethod.GET, "/api/v1/inventory/alerts?expiryDays=30", null, null));
        assertTrue(alerts.path("success").asBoolean());

        boolean scannerLow = false;
        boolean cartonLow = false;
        for (JsonNode item : alerts.path("data").path("lowStockItems")) {
            String productId = item.path("productId").asText();
            if (SCANNER.toString().equals(productId)) {
                scannerLow = true;
                assertEquals(1.0, item.path("totalAvailable").asDouble(), 0.001);
            }
            if (CARTON.toString().equals(productId)) {
                cartonLow = true;
                assertEquals(8.0, item.path("totalAvailable").asDouble(), 0.001);
            }
        }
        assertTrue(scannerLow, "scanner below min_stock_level=5 should alert");
        assertTrue(cartonLow, "carton below min_stock_level=50 should alert even with remaining stock");

        boolean expiringFound = false;
        for (JsonNode batch : alerts.path("data").path("expiringBatches")) {
            if (nearExpiryBatch.toString().equals(batch.path("batchId").asText())) {
                expiringFound = true;
                assertEquals(5, batch.path("daysUntilExpiry").asInt());
                assertEquals(8.0, batch.path("quantityOnHand").asDouble(), 0.001);
            }
        }
        assertTrue(expiringFound, "near-expiry carton batch should appear");

        JsonNode stocks = body(exchange(adminToken, HCM, HttpMethod.GET, "/api/v1/inventory/stocks?onlyAvailable=true", null, null));
        assertTrue(stocks.path("data").path("totalElements").asInt() >= 1);
        JsonNode summary = body(exchange(adminToken, HCM, HttpMethod.GET, "/api/v1/inventory/summary", null, null));
        assertTrue(summary.path("data").path("totalElements").asInt() >= 1);
        JsonNode movements = body(exchange(adminToken, HCM, HttpMethod.GET, "/api/v1/inventory/movements?size=5", null, null));
        assertTrue(movements.path("success").asBoolean());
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
