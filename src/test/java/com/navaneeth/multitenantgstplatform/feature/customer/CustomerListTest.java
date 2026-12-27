package com.navaneeth.multitenantgstplatform.feature.customer;

import com.fasterxml.jackson.databind.JsonNode;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerListTest extends IntegrationTest {

    @Test
    void listIsPagedAndSearchable() {
        Business business = testData.createBusiness();
        testData.createCustomer("Asha Traders", business.token());
        testData.createCustomer("Bala Stores", business.token());

        assertThat(names(list(business, "?size=2"))).containsExactly("Asha Traders", "Bala Stores");
        assertThat(names(list(business, "?size=2&page=1"))).containsExactly("Customer");
        assertThat(names(list(business, "?search=STORES"))).containsExactly("Bala Stores");
    }

    @Test
    void otherBusinessesCustomersAreNotListed() {
        Business business = testData.createBusiness();
        Business other = testData.createBusiness();
        testData.createCustomer("Other Customer", other.token());

        assertThat(names(list(business, "?search=other"))).isEmpty();
    }

    private JsonNode list(Business business, String query) {
        return api.get("/customers" + query, business.token()).data();
    }

    private List<String> names(JsonNode page) {
        List<String> names = new ArrayList<>();
        page.get("content").forEach(customer -> names.add(customer.get("name").asText()));
        return names;
    }
}
