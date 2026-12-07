package com.thanhnh.smartinventory.returns;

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

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ReturnsAndCycleCountFlowTest {

    private static final UUID HCM = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID HN = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID HCM_STORAGE_A = UUID.fromString("66666666-6666-6666-6666-666666666662");
    private static final UUID HCM_STORAGE_ZONE = UUID.fromString("55555555-5555-5555-5555-555555555552");
    private static final UUID HCM_QUARANTINE = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID BOTTLE = UUID.fromString("77777777-7777-7777-7777-777777777771");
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
    void receiveInspectRestocksGoodQtyAndWritesOffDamageIdempotently() throws Exception {
        clearProductStock(BOTTLE);

        Map<String, Object> payload = Map.of(
                "reason", "DAMAGED",
                "note", "COD refused damaged carton",
                "items", List.of(Map.of("productId", BOTTLE.toString(), "returnedQty", 5))
        );
        String receiveIdem = "rma-" + UUID.randomUUID();
        JsonNode first = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/returns", payload, receiveIdem));
        JsonNode second = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/returns", payload, receiveIdem));
        assertEquals("RECEIVED", first.path("data").path("status").asText());
        assertEquals(first.path("data").path("id").asText(), second.path("data").path("id").asText());
        assertEquals(HCM_QUARANTINE.toString(), first.path("data").path("quarantineLocationId").asText());
        assertEquals(5.0, onHand(HCM, HCM_QUARANTINE, BOTTLE), 0.001);
        String rmaId = first.path("data").path("id").asText();
        String itemId = first.path("data").path("items").get(0).path("id").asText();

        Map<String, Object> inspectPayload = Map.of(
                "items", List.of(Map.of(
                        "itemId", itemId,
                        "goodQty", 3,
                        "damagedQty", 2,
                        "restockLocationId", HCM_STORAGE_A.toString()
                ))
        );
        String inspectIdem = "inspect-" + UUID.randomUUID();
        JsonNode inspected = body(exchange(
                adminToken, HCM, HttpMethod.POST, "/api/v1/returns/" + rmaId + "/inspect", inspectPayload, inspectIdem));
        JsonNode inspectedAgain = body(exchange(
                adminToken, HCM, HttpMethod.POST, "/api/v1/returns/" + rmaId + "/inspect", inspectPayload, inspectIdem));
        assertEquals("COMPLETED", inspected.path("data").path("status").asText());
        assertEquals(inspected.path("data").path("id").asText(), inspectedAgain.path("data").path("id").asText());
        assertEquals("PARTIAL", inspected.path("data").path("items").get(0).path("disposition").asText());
        assertEquals(0.0, onHand(HCM, HCM_QUARANTINE, BOTTLE), 0.001);
        assertEquals(3.0, onHand(HCM, HCM_STORAGE_A, BOTTLE), 0.001);
        assertEquals(1, count(
                "select count(*) from stock_movements where movement_type = 'RETURN' and reference_id = ?",
                UUID.fromString(rmaId)
        ));
        assertEquals(1, count(
                "select count(*) from stock_movements where movement_type = 'PUTAWAY' and reference_id = ?",
                UUID.fromString(rmaId)
        ));
        assertEquals(1, count(
                "select count(*) from stock_movements where movement_type = 'ADJUSTMENT' and reference_id = ? and note = 'WRITE_OFF_DAMAGED_RETURN'",
                UUID.fromString(rmaId)
        ));
    }

    @Test
    void cycleCountWithVarianceGoesPendingThenManagerApproveAdjustsStock() throws Exception {
        clearProductStock(SCANNER);
        seedStock(HCM, HCM_STORAGE_A, SCANNER, null, 10);

        JsonNode created = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/cycle-counts", Map.of(
                "zoneId", HCM_STORAGE_ZONE.toString(),
                "blindCount", true,
                "note", "Month-end scanner count"
        ), null));
        assertEquals("OPEN", created.path("data").path("status").asText());
        assertTrue(created.path("data").path("blindCount").asBoolean());
        String sessionId = created.path("data").path("id").asText();
        java.util.ArrayList<Map<String, Object>> submitItems = new java.util.ArrayList<>();
        JsonNode scannerItem = null;
        for (JsonNode candidate : created.path("data").path("items")) {
            double counted = candidate.path("systemQty").asDouble();
            if (HCM_STORAGE_A.toString().equals(candidate.path("locationId").asText())
                    && SCANNER.toString().equals(candidate.path("productId").asText())) {
                scannerItem = candidate;
                counted = 7;
            }
            submitItems.add(Map.of(
                    "itemId", candidate.path("id").asText(),
                    "countedQty", counted
            ));
        }
        assertTrue(scannerItem != null, "scanner bin should be snapshotted");
        assertEquals(10.0, scannerItem.path("systemQty").asDouble(), 0.001);

        JsonNode submitted = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/cycle-counts/" + sessionId + "/submit",
                Map.of("items", submitItems),
                null));
        assertEquals("PENDING_APPROVAL", submitted.path("data").path("status").asText());
        double variance = 0;
        for (JsonNode candidate : submitted.path("data").path("items")) {
            if (SCANNER.toString().equals(candidate.path("productId").asText())) {
                variance = candidate.path("varianceQty").asDouble();
            }
        }
        assertEquals(-3.0, variance, 0.001);

        String approveIdem = "cc-approve-" + UUID.randomUUID();
        JsonNode approved = body(exchange(
                managerToken, HCM, HttpMethod.POST, "/api/v1/cycle-counts/" + sessionId + "/approve", null, approveIdem));
        JsonNode approvedAgain = body(exchange(
                managerToken, HCM, HttpMethod.POST, "/api/v1/cycle-counts/" + sessionId + "/approve", null, approveIdem));
        assertEquals("APPROVED", approved.path("data").path("status").asText());
        assertEquals(approved.path("data").path("id").asText(), approvedAgain.path("data").path("id").asText());
        assertEquals(7.0, onHand(HCM, HCM_STORAGE_A, SCANNER), 0.001);
        assertEquals(7.0, available(HCM, HCM_STORAGE_A, SCANNER), 0.001);
        assertEquals(1, count(
                "select count(*) from stock_movements where movement_type = 'ADJUSTMENT' and reference_id = ?",
                UUID.fromString(sessionId)
        ));
    }

    @Test
    void managerCannotOperateOnHnWarehouse() throws Exception {
        ResponseEntity<String> forbidden = exchange(managerToken, HN, HttpMethod.GET, "/api/v1/returns", null, null);
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());
        assertFalse(objectMapper.readTree(forbidden.getBody()).path("success").asBoolean());

        ResponseEntity<String> counts = exchange(managerToken, HN, HttpMethod.GET, "/api/v1/cycle-counts", null, null);
        assertEquals(HttpStatus.FORBIDDEN, counts.getStatusCode());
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
