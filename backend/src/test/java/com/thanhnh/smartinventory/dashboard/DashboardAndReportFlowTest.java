package com.thanhnh.smartinventory.dashboard;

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

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DashboardAndReportFlowTest {

    private static final UUID HCM = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID HN = UUID.fromString("44444444-4444-4444-4444-444444444444");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private String adminToken;
    private String managerToken;

    @BeforeAll
    void login() throws Exception {
        adminToken = token("admin", "Admin@123");
        managerToken = token("manager_hcm", "Manager@123");
    }

    @Test
    void overviewReturnsKpisAndManagerCannotReadHn() throws Exception {
        JsonNode body = body(exchange(adminToken, HCM, "/api/v1/dashboard/overview?days=30"));
        JsonNode data = body.path("data");
        assertTrue(body.path("success").asBoolean());
        assertTrue(data.has("totalSkusInStock"));
        assertTrue(data.has("totalOnHand"));
        assertTrue(data.has("totalAvailable"));
        assertTrue(data.has("totalAllocated"));
        assertTrue(data.has("lowStockCount"));
        assertTrue(data.has("expiringBatchCount"));
        assertTrue(data.has("warehouseUtilizationPercent"));
        assertTrue(data.path("pendingTasks").has("putawayPending"));
        assertTrue(data.path("ordersByChannel").isArray());
        assertEquals(5, data.path("ordersByChannel").size());
        assertTrue(data.path("inboundOutboundTrend").isArray());
        assertTrue(data.path("topMovingSkus").isArray());
        assertTrue(data.path("deadStock").isArray());

        ResponseEntity<String> forbidden = exchangeRaw(managerToken, HN, "/api/v1/dashboard/overview");
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());
        assertFalse(objectMapper.readTree(forbidden.getBody()).path("success").asBoolean());
    }

    @Test
    void exportsReturnNonEmptyXlsxAndCsv() {
        assertExport("/api/v1/reports/inventory-stocks/export?format=xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        assertExport("/api/v1/reports/inventory-stocks/export?format=csv", "text/csv");
        assertExport("/api/v1/reports/stock-movements/export?format=xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        assertExport("/api/v1/reports/stock-movements/export?format=csv", "text/csv");
        assertExport("/api/v1/reports/dead-stock/export?format=xlsx&days=30",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        assertExport("/api/v1/reports/dead-stock/export?format=csv&days=30", "text/csv");
    }

    private void assertExport(String path, String contentType) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        headers.set("X-Warehouse-Id", HCM.toString());
        ResponseEntity<byte[]> response = restTemplate.exchange(
                path, HttpMethod.GET, new HttpEntity<>(headers), byte[].class);
        assertEquals(HttpStatus.OK, response.getStatusCode(), path);
        assertTrue(response.getHeaders().getContentType() != null
                && response.getHeaders().getContentType().toString().contains(contentType.split(";")[0]), path);
        assertTrue(response.getBody() != null && response.getBody().length > 0, path);
        String disposition = response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
        assertTrue(disposition != null && disposition.contains("attachment"), path);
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

    private JsonNode body(ResponseEntity<String> response) throws Exception {
        assertTrue(response.getStatusCode().is2xxSuccessful(), () -> response.getBody());
        return objectMapper.readTree(response.getBody());
    }

    private ResponseEntity<String> exchange(String token, UUID warehouseId, String path) {
        return exchangeRaw(token, warehouseId, path);
    }

    private ResponseEntity<String> exchangeRaw(String token, UUID warehouseId, String path) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("X-Warehouse-Id", warehouseId.toString());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), String.class);
    }
}
