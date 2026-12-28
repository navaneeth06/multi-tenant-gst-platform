package com.navaneeth.multitenantgstplatform.infrastructure.seeder;

import com.fasterxml.jackson.databind.JsonNode;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DemoSeederTest extends IntegrationTest {

    @Autowired
    private DemoSeeder demoSeeder;

    private String token;

    @BeforeEach
    void seedTwice() {
        demoSeeder.seed();
        demoSeeder.seed();
        token = api.post("/auth/login",
                Map.of("email", DemoSeeder.DEMO_EMAIL, "password", DemoSeeder.DEMO_PASSWORD), null).text("accessToken");
    }

    @Test
    void demoUserSeesInvoicesOfBothTaxTypes() {
        JsonNode page = api.get("/invoices?size=100", token).data();

        Set<String> taxTypes = new HashSet<>();
        for (JsonNode invoice : page.get("content")) {
            taxTypes.add(api.get("/invoices/" + invoice.get("id").asText(), token).text("taxType"));
        }

        assertThat(page.get("totalElements").asInt()).isEqualTo(24);
        assertThat(taxTypes).containsExactlyInAnyOrder("INTRA_STATE", "INTER_STATE");
    }

    @Test
    void demoUserCanInvoiceButNotManageUsers() {
        Map<String, Object> invoice = Map.of(
                "branchId", firstId("/invoices/branches"),
                "customerId", firstOnPage("/customers"),
                "items", List.of(Map.of("productId", firstOnPage("/products"), "quantity", 1)));
        Map<String, String> user = Map.of("name", "Someone", "email", "someone@test.in", "password", "Password1");

        assertThat(api.post("/invoices/preview", invoice, token).status()).isEqualTo(200);
        assertThat(api.post("/users", user, token).status()).isEqualTo(403);
        assertThat(api.post("/roles", Map.of("name", "Admin2", "slug", "admin2"), token).status()).isEqualTo(403);
    }

    @Test
    void demoUserCanEditCustomersAndProductsButNotDeleteThem() {
        String customerId = firstOnPage("/customers");
        String productId = firstOnPage("/products");

        assertThat(api.patch("/customers/" + customerId, Map.of("phone", "9800000000"), token).status()).isEqualTo(200);
        assertThat(api.delete("/customers/" + customerId, token).status()).isEqualTo(403);
        assertThat(api.delete("/products/" + productId, token).status()).isEqualTo(403);
    }

    private String firstId(String path) {
        return api.get(path, token).data().get(0).get("id").asText();
    }

    private String firstOnPage(String path) {
        return api.get(path, token).data().get("content").get(0).get("id").asText();
    }
}
