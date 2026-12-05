package com.thanhnh.smartinventory;

import com.thanhnh.smartinventory.common.api.ApiResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmartInventoryApplicationTests {

    @Test
    void apiResponseWrapsSuccessPayload() {
        ApiResponse<String> response = ApiResponse.ok("created", "WH-HCM");
        assertTrue(response.success());
        assertEquals("created", response.message());
        assertEquals("WH-HCM", response.data());
    }
}
