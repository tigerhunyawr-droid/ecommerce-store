package com.taimoor.store.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Regression test for the lazy-loading bug: with open-in-view=false, mapping
 * an entity to its response DTO after the service transaction ends throws
 * LazyInitializationException (HTTP 500) when the DTO reads a lazy
 * association — order items, or a cart item's product. @Transactional test
 * classes mask this because the test transaction keeps the session open, so
 * this class runs WITHOUT @Transactional, like the real app. Every DTO must
 * be built inside the service transaction, or the association must be
 * fetch-joined in the repository query.
 */
@SpringBootTest
@AutoConfigureMockMvc
class StoreNoTransactionControllerTest {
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

    @Test
    void getOrderAfterCheckoutLoadsItemsWithoutLazyFailure() throws Exception {
        long productId = createProduct("NT-001", 100000L, 5);
        mvc.perform(post("/api/v1/cart/items").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerKey\":\"nt-cust-1\",\"productId\":" + productId
                                + ",\"quantity\":2}"))
                .andExpect(status().isCreated());
        MvcResult checkout = mvc.perform(post("/api/v1/orders/checkout").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerKey\":\"nt-cust-1\",\"shippingName\":\"Taimoor\","
                                + "\"shippingAddress\":\"Street 1\",\"shippingCity\":\"Lahore\","
                                + "\"shippingPostalCode\":\"54000\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String orderNumber = com.jayway.jsonpath.JsonPath.read(
                checkout.getResponse().getContentAsString(), "$.orderNumber");

        // Fresh GET, outside any test transaction: items must already be loaded.
        mvc.perform(get("/api/v1/orders/" + orderNumber).header("X-API-Key", KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].lineTotalMinor").value(200000))
                .andExpect(jsonPath("$.totalMinor").value(200000));
    }

    @Test
    void getCartLoadsProductDetailsWithoutLazyFailure() throws Exception {
        long productId = createProduct("NT-002", 75000L, 5);
        mvc.perform(post("/api/v1/cart/items").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerKey\":\"nt-cust-2\",\"productId\":" + productId
                                + ",\"quantity\":1}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/cart?customerKey=nt-cust-2").header("X-API-Key", KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].productName").value("Product NT-002"))
                .andExpect(jsonPath("$.totalMinor").value(75000));
    }

    @Test
    void listOrdersLoadsItemsWithoutLazyFailure() throws Exception {
        long productId = createProduct("NT-003", 50000L, 5);
        mvc.perform(post("/api/v1/cart/items").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerKey\":\"nt-cust-3\",\"productId\":" + productId
                                + ",\"quantity\":1}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/orders/checkout").header("X-API-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerKey\":\"nt-cust-3\",\"shippingName\":\"Taimoor\","
                                + "\"shippingAddress\":\"Street 1\",\"shippingCity\":\"Lahore\","
                                + "\"shippingPostalCode\":\"54000\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/orders?customerKey=nt-cust-3").header("X-API-Key", KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].items.length()").value(1));
    }
}
