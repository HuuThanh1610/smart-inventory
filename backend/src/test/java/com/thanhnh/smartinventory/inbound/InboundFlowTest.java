package com.thanhnh.smartinventory.inbound;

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

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class InboundFlowTest {

    private static final UUID HCM = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID HN = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID RECEIVING = UUID.fromString("66666666-6666-6666-6666-666666666661");
    private static final UUID STORAGE = UUID.fromString("66666666-6666-6666-6666-666666666662");
    private static final UUID BOTTLE = UUID.fromString("77777777-7777-7777-7777-777777777771");
    private static final UUID CARTON = UUID.fromString("77777777-7777-7777-7777-777777777772");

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
    void poReceivePutawayMovesStockAndIsIdempotent() throws Exception {
        jdbcTemplate.update("delete from inventory_stocks where location_id = ?", RECEIVING);
        JsonNode created = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/purchase-orders", Map.of(
                "supplierName", "Tan Hiep Phat",
                "items", java.util.List.of(
                        Map.of("productId", BOTTLE.toString(), "orderedQty", 20),
                        Map.of("productId", CARTON.toString(), "orderedQty", 10)
                )
        ), null));
        assertTrue(created.path("success").asBoolean());
        String poId = created.path("data").path("id").asText();

        JsonNode confirmed = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/purchase-orders/" + poId + "/confirm", null, null));
        assertEquals("CONFIRMED", confirmed.path("data").path("status").asText());
        String cartonItemId = null;
        String bottleItemId = null;
        for (JsonNode item : confirmed.path("data").path("items")) {
            if (BOTTLE.toString().equals(item.path("productId").asText())) {
                bottleItemId = item.path("id").asText();
            }
            if (CARTON.toString().equals(item.path("productId").asText())) {
                cartonItemId = item.path("id").asText();
            }
        }
        assertNotNull(bottleItemId);
        assertNotNull(cartonItemId);

        Map<String, Object> receivePayload = Map.of(
                "purchaseOrderId", poId,
                "receivingLocationId", RECEIVING.toString(),
                "items", java.util.List.of(
                        Map.of("purchaseOrderItemId", bottleItemId, "receivedQty", 20),
                        Map.of(
                                "purchaseOrderItemId", cartonItemId,
                                "receivedQty", 10,
                                "batchNumber", "BATCH-TEST-001",
                                "expiryDate", "2027-12-31"
                        )
                )
        );
        String idem = "grn-" + UUID.randomUUID();
        JsonNode first = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/goods-receipts", receivePayload, idem));
        JsonNode second = body(exchange(adminToken, HCM, HttpMethod.POST, "/api/v1/goods-receipts", receivePayload, idem));
        assertEquals(first.path("data").path("id").asText(), second.path("data").path("id").asText());
        assertEquals(1, count("select count(*) from goods_receipts where purchase_order_id = ?", UUID.fromString(poId)));

        JsonNode tasks = body(exchange(adminToken, HCM, HttpMethod.GET, "/api/v1/putaway-tasks?status=PENDING", null, null));
        assertTrue(tasks.path("data").path("totalElements").asInt() >= 2);
        String taskId = tasks.path("data").path("items").get(0).path("id").asText();

        String putIdem = "put-" + UUID.randomUUID();
        Map<String, Object> confirmBody = Map.of("actualLocationId", STORAGE.toString());
        JsonNode putFirst = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/putaway-tasks/" + taskId + "/confirm", confirmBody, putIdem));
        JsonNode putSecond = body(exchange(adminToken, HCM, HttpMethod.POST,
                "/api/v1/putaway-tasks/" + taskId + "/confirm", confirmBody, putIdem));
        assertEquals("COMPLETED", putFirst.path("data").path("status").asText());
        assertEquals(putFirst.path("data").path("id").asText(), putSecond.path("data").path("id").asText());

        Double receivingQty = jdbcTemplate.queryForObject(
                "select coalesce(sum(quantity_on_hand),0) from inventory_stocks where location_id = ? and product_id = ?",
                Double.class,
                UUID.fromString(putFirst.path("data").path("fromLocationId").asText()),
                UUID.fromString(putFirst.path("data").path("productId").asText())
        );
        Double storageQty = jdbcTemplate.queryForObject(
                "select coalesce(sum(quantity_on_hand),0) from inventory_stocks where location_id = ? and product_id = ?",
                Double.class,
                STORAGE,
                UUID.fromString(putFirst.path("data").path("productId").asText())
        );
        assertEquals(0.0, receivingQty, 0.001);
        assertTrue(storageQty > 0);

        Integer inboundMoves = jdbcTemplate.queryForObject(
                "select count(*) from stock_movements where movement_type = 'INBOUND_RECEIVE' and reference_id = ?",
                Integer.class,
                UUID.fromString(first.path("data").path("id").asText())
        );
        Integer putawayMoves = jdbcTemplate.queryForObject(
                "select count(*) from stock_movements where movement_type = 'PUTAWAY' and reference_id = ?",
                Integer.class,
                UUID.fromString(taskId)
        );
        assertEquals(2, inboundMoves);
        assertEquals(1, putawayMoves);
    }

    @Test
    void managerCannotReadHnPurchaseOrders() throws Exception {
        ResponseEntity<String> response = exchange(
                managerToken,
                HN,
                HttpMethod.GET,
                "/api/v1/purchase-orders",
                null,
                null
        );
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        JsonNode body = objectMapper.readTree(response.getBody());
        assertEquals(false, body.path("success").asBoolean());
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
