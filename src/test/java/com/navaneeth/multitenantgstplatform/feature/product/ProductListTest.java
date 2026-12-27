package com.navaneeth.multitenantgstplatform.feature.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProductListTest extends IntegrationTest {

    @Test
    void listIsPagedByName() {
        Business business = testData.createBusiness();
        testData.createProduct("Anchor", "ANC-1", business.token());
        testData.createProduct("Bolt", "BLT-1", business.token());

        JsonNode firstPage = list(business, "?size=2");

        assertThat(firstPage.get("totalElements").asInt()).isEqualTo(3);
        assertThat(names(firstPage)).containsExactly("Anchor", "Bolt");
        assertThat(names(list(business, "?size=2&page=1"))).containsExactly("Product");
    }

    @Test
    void searchMatchesNameOrSku() {
        Business business = testData.createBusiness();
        testData.createProduct("Anchor", "ANC-1", business.token());

        assertThat(names(list(business, "?search=anch"))).containsExactly("Anchor");
        assertThat(names(list(business, "?search=sku-1"))).containsExactly("Product");
    }

    @Test
    void activeOnlyLeavesOutInactiveProductsWhenSearching() {
        Business business = testData.createBusiness();
        api.patch("/products/" + business.productId(), Map.of("active", false), business.token());

        assertThat(names(list(business, "?search=product"))).containsExactly("Product");
        assertThat(names(list(business, "?search=product&activeOnly=true"))).isEmpty();
    }

    @Test
    void pageSizeIsLimited() {
        Business business = testData.createBusiness();

        assertThat(api.get("/products?size=500", business.token()).status()).isEqualTo(400);
    }

    private JsonNode list(Business business, String query) {
        return api.get("/products" + query, business.token()).data();
    }

    private List<String> names(JsonNode page) {
        List<String> names = new ArrayList<>();
        page.get("content").forEach(product -> names.add(product.get("name").asText()));
        return names;
    }
}
