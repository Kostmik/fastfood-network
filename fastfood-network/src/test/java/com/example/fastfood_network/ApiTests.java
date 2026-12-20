package com.example.fastfood_network;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Clock;
import java.time.LocalDate;

@SpringBootTest
@Transactional
class ApiTests {
    private final MockMvc browser;
    private final Clock clock;

    @Autowired
    ApiTests(WebApplicationContext context, Clock clock) {
        browser = MockMvcBuilders.webAppContextSetup(context).build();
        this.clock = clock;
    }

    @Test
    void customDishKeepsItsPriceAndIllustrationInAnOrder() throws Exception {
        String response =
                browser.perform(
                                post("/api/menu")
                                        .param("name", "Раф")
                                        .param("price", "235")
                                        .param("image", "coffee"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String code =
                new com.fasterxml.jackson.databind.ObjectMapper()
                        .readTree(response)
                        .get("code")
                        .asText();
        String id =
                browser.perform(post("/api/orders")).andReturn().getResponse().getContentAsString();
        browser.perform(
                        post("/api/orders/" + id + "/edit")
                                .param("code", code)
                                .param("quantity", "1"))
                .andExpect(status().isOk());
        browser.perform(post("/api/orders/" + id + "/submit")).andExpect(status().isOk());
        String dish = "$.orders['" + id + "'].lines['" + code + "'].dish";
        browser.perform(get("/api/state"))
                .andExpect(jsonPath("$.menu['" + code + "'].image").value("coffee"))
                .andExpect(jsonPath(dish + ".price").value(235))
                .andExpect(jsonPath(dish + ".name").value("Раф"));
    }

    @Test
    void invalidDishAndDuplicateProductAreRejected() throws Exception {
        browser.perform(
                        post("/api/menu")
                                .param("name", "Раф")
                                .param("price", "0")
                                .param("image", "coffee"))
                .andExpect(status().isConflict());
        browser.perform(
                        post("/api/menu")
                                .param("name", "Раф")
                                .param("price", "1")
                                .param("image", "other"))
                .andExpect(status().isConflict());
        browser.perform(post("/api/stocks").param("name", "  сЫр  "))
                .andExpect(status().isConflict());
    }

    @Test
    void editingAndRemovingDishPreservesPlacedOrders() throws Exception {
        String id =
                browser.perform(post("/api/orders")).andReturn().getResponse().getContentAsString();
        String order = "/api/orders/" + id;
        browser.perform(post(order + "/edit").param("code", "cola").param("quantity", "1"))
                .andExpect(status().isOk());
        browser.perform(post(order + "/submit")).andExpect(status().isOk());
        browser.perform(
                        put("/api/menu/cola")
                                .param("name", "Лимонад")
                                .param("price", "145")
                                .param("image", "coffee"))
                .andExpect(status().isOk());
        browser.perform(get("/api/state"))
                .andExpect(jsonPath("$.menu.cola.price").value(145))
                .andExpect(jsonPath("$.menu.cola.image").value("coffee"));
        browser.perform(delete("/api/menu/cola")).andExpect(status().isOk());
        browser.perform(get("/api/state"))
                .andExpect(jsonPath("$.menu.cola").doesNotExist())
                .andExpect(jsonPath("$.orders['" + id + "'].lines.cola.dish.price").value(110))
                .andExpect(jsonPath("$.orders['" + id + "'].lines.cola.dish.name").value("Кола"));
    }

    @Test
    void deletedDishCanBeRemovedFromDraft() throws Exception {
        String id =
                browser.perform(post("/api/orders")).andReturn().getResponse().getContentAsString();
        String order = "/api/orders/" + id;
        browser.perform(post(order + "/edit").param("code", "coffee").param("quantity", "2"))
                .andExpect(status().isOk());
        browser.perform(delete("/api/menu/coffee")).andExpect(status().isOk());
        browser.perform(post(order + "/submit")).andExpect(status().isConflict());
        browser.perform(post(order + "/edit").param("code", "coffee").param("quantity", "0"))
                .andExpect(status().isOk());
    }

    @Test
    void archivedStockRestoresItsBatches() throws Exception {
        String stockId =
                browser.perform(post("/api/stocks").param("name", "Редис"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String path = "/api/stocks/" + stockId;
        browser.perform(put(path).param("name", "Морковь")).andExpect(status().isOk());
        String purchase =
                browser.perform(post("/api/purchases").param("supplier", "АгроФуд"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String delivery = "/api/purchases/" + purchase;
        browser.perform(
                        post(delivery + "/items")
                                .param("product", "Морковь")
                                .param("kg", "3")
                                .param("expiry", LocalDate.now(clock).plusDays(1).toString()))
                .andExpect(status().isOk());
        browser.perform(delete(path)).andExpect(status().isConflict());
        browser.perform(put(path).param("name", "Редис")).andExpect(status().isConflict());
        for (String step :
                new String[] {"SENT", "CONFIRMED", "SHIPPED", "ARRIVED", "PASSED", "ACCEPTED"}) {
            browser.perform(post(delivery + "/" + step)).andExpect(status().isOk());
        }
        browser.perform(delete(path)).andExpect(status().isOk());
        String stock = "$.stocks['" + stockId + "']";
        browser.perform(get("/api/state"))
                .andExpect(jsonPath(stock).doesNotExist())
                .andExpect(jsonPath("$.archivedProducts['" + stockId + "']").value("Морковь"));
        browser.perform(post(path + "/restore")).andExpect(status().isOk());
        browser.perform(get("/api/state"))
                .andExpect(jsonPath(stock + ".available").value(3))
                .andExpect(jsonPath(stock + ".batches['" + purchase + "-1'].kg").value(3));
    }

    @Test
    void orderStateAndCompletion() throws Exception {
        String id =
                browser.perform(post("/api/orders"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String path = "/api/orders/" + id;
        browser.perform(post(path + "/edit").param("code", "cola").param("quantity", "2"))
                .andExpect(status().isOk());
        browser.perform(post(path + "/submit")).andExpect(status().isOk());
        browser.perform(post(path + "/start")).andExpect(status().isOk());
        browser.perform(post(path + "/cancel")).andExpect(status().isConflict());
        browser.perform(post(path + "/ready").param("code", "cola")).andExpect(status().isOk());
        browser.perform(post(path + "/complete")).andExpect(status().isOk());
        browser.perform(get("/api/state"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders['" + id + "'].stage").value("COMPLETED"))
                .andExpect(jsonPath("$.orders['" + id + "'].lines.cola.dish.price").value(110))
                .andExpect(jsonPath("$.orders['" + id + "'].history.length()").value(5))
                .andExpect(jsonPath("$.pending").value(1));
    }

    @Test
    void purchaseAppearsInStock() throws Exception {
        String stockId =
                browser.perform(post("/api/stocks").param("name", "Огурцы"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String stock = "$.stocks['" + stockId + "']";
        browser.perform(get("/api/state")).andExpect(jsonPath(stock + ".available").value(0));
        String id =
                browser.perform(post("/api/purchases").param("supplier", "АгроФуд"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String path = "/api/purchases/" + id;
        browser.perform(
                        post(path + "/items")
                                .param("product", "Огурцы")
                                .param("kg", "1.5")
                                .param("expiry", LocalDate.now(clock).plusDays(1).toString()))
                .andExpect(status().isOk());
        for (String step :
                new String[] {"SENT", "CONFIRMED", "SHIPPED", "ARRIVED", "PASSED", "ACCEPTED"}) {
            browser.perform(post(path + "/" + step)).andExpect(status().isOk());
        }
        browser.perform(get("/api/state"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purchases['" + id + "'].stage").value("ACCEPTED"))
                .andExpect(jsonPath(stock + ".available").value(1.5))
                .andExpect(
                        jsonPath("$.stocks.*.batches['" + id + "-1'].kg")
                                .value(org.hamcrest.Matchers.hasItem(1.5)));
    }
}
