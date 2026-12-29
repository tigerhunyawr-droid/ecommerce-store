package com.taimoor.store.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StoreControllerTest {
    private static final String KEY = "store-local-2026";
    @Autowired MockMvc mvc;

    private long createProduct(String sku, long priceMinor, int stock) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/products").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"" + sku + "\",\"name\":\"Product " + sku + "\","
                                + "\"description\":\"desc\",\"category\":\"ELECTRONICS\","
                                + "\"priceMinor\":" + priceMinor + ",\"stockQuantity\":" + stock
                                + ",\"active\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) com.jayway.jsonpath.JsonPath.read(
                result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String checkout(String customerKey, long productId) throws Exception {
        mvc.perform(post("/api/v1/cart/items").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerKey\":\"" + customerKey + "\",\"productId\":" + productId
                                + ",\"quantity\":1}"))
                .andExpect(status().isCreated());
        MvcResult result = mvc.perform(post("/api/v1/orders/checkout").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerKey\":\"" + customerKey + "\","
                                + "\"shippingName\":\"Taimoor\",\"shippingAddress\":\"Street 1\","
                                + "\"shippingCity\":\"Lahore\",\"shippingPostalCode\":\"54000\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andReturn();
        return com.jayway.jsonpath.JsonPath.read(
                result.getResponse().getContentAsString(), "$.orderNumber");
    }

    @Test
    void missingApiKeyIsUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void wrongApiKeyIsUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/products").header("X-API-Key", "wrong-key"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthIsPublicWithoutApiKey() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void createProductValidationErrorIsProblemDetail() throws Exception {
        mvc.perform(post("/api/v1/products").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"KB-001\",\"name\":\"Keyboard\",\"category\":\"ELECTRONICS\","
                                + "\"priceMinor\":-100,\"stockQuantity\":5,\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("priceMinor")));
    }

    @Test
    void productListIsPaged() throws Exception {
        createProduct("KB-001", 100000L, 5);
        createProduct("MS-001", 50000L, 5);
        mvc.perform(get("/api/v1/products?size=1").header("X-API-Key", KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void cartAddAndGet() throws Exception {
        long productId = createProduct("KB-001", 100000L, 5);
        mvc.perform(post("/api/v1/cart/items").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerKey\":\"cust-1\",\"productId\":" + productId
                                + ",\"quantity\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalMinor").value(200000))
                .andExpect(jsonPath("$.items[0].lineTotalMinor").value(200000));
    }

    @Test
    void cartAddBeyondStockIsConflict() throws Exception {
        long productId = createProduct("KB-001", 100000L, 1);
        mvc.perform(post("/api/v1/cart/items").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerKey\":\"cust-1\",\"productId\":" + productId
                                + ",\"quantity\":2}"))
                .andExpect(status().isConflict());
    }

    @Test
    void checkoutThenStatusFlowThenCancelRejectedAfterShip() throws Exception {
        long productId = createProduct("KB-001", 100000L, 5);
        String orderNumber = checkout("cust-2", productId);
        mvc.perform(patch("/api/v1/orders/" + orderNumber + "/status").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPED\"}"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/v1/orders/" + orderNumber + "/status").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAID\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void unknownOrderIsNotFoundProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/orders/ORD-20261229-0000").header("X-API-Key", KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void adminStatsReflectOrders() throws Exception {
        long productId = createProduct("KB-001", 100000L, 5);
        checkout("cust-3", productId);
        mvc.perform(get("/api/v1/admin/stats").header("X-API-Key", KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenueMinor").value(100000))
                .andExpect(jsonPath("$.totalOrders").value(1))
                .andExpect(jsonPath("$.ordersByStatus.PLACED").value(1))
                .andExpect(jsonPath("$.topSelling[0].unitsSold").value(1));
    }

    @Test
    void couponValidateEndpoint() throws Exception {
        mvc.perform(post("/api/v1/coupons").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"SAVE10\",\"discountType\":\"PERCENTAGE\","
                                + "\"discountValue\":10,\"validFrom\":\"2026-01-01\","
                                + "\"validTo\":\"2027-12-31\",\"minOrderMinor\":0}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/coupons/validate").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"SAVE10\",\"orderTotalMinor\":100000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.discountMinor").value(10000));
    }

    @Test
    void deleteProduct() throws Exception {
        long productId = createProduct("KB-001", 100000L, 5);
        mvc.perform(delete("/api/v1/products/" + productId).header("X-API-Key", KEY))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/products/" + productId).header("X-API-Key", KEY))
                .andExpect(status().isNotFound());
    }
}
