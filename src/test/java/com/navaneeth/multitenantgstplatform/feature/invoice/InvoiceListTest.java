package com.navaneeth.multitenantgstplatform.feature.invoice;

import com.fasterxml.jackson.databind.JsonNode;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceListTest extends IntegrationTest {

    @Test
    void listIsPagedNewestFirst() {
        Business business = createBusinessWithInvoices(3);

        JsonNode firstPage = list(business, "?size=2");
        JsonNode secondPage = list(business, "?size=2&page=1");

        assertThat(firstPage.get("totalElements").asInt()).isEqualTo(3);
        assertThat(firstPage.get("totalPages").asInt()).isEqualTo(2);
        assertThat(numbers(firstPage)).containsExactly("0003", "0002");
        assertThat(numbers(secondPage)).containsExactly("0001");
    }

    @Test
    void searchMatchesInvoiceNumberOrCustomerName() {
        Business business = createBusinessWithInvoices(3);

        assertThat(numbers(list(business, "?search=0002"))).containsExactly("0002");
        assertThat(numbers(list(business, "?search=CUSTOMER"))).hasSize(3);
        assertThat(numbers(list(business, "?search=nobody"))).isEmpty();
    }

    @Test
    void listCanBeFilteredByBranch() {
        Business business = createBusinessWithInvoices(2);
        testData.createInvoice(business, business.secondBranchId(), business.token());

        JsonNode secondBranch = list(business, "?branchId=" + business.secondBranchId());

        assertThat(numbers(secondBranch)).containsExactly("0003");
    }

    @Test
    void pageSizeIsLimited() {
        Business business = testData.createBusiness();

        assertThat(api.get("/invoices?size=500", business.token()).status()).isEqualTo(400);
    }

    private Business createBusinessWithInvoices(int count) {
        Business business = testData.createBusiness();
        for (int i = 0; i < count; i++) {
            testData.createInvoice(business, business.branchId(), business.token());
        }
        return business;
    }

    private JsonNode list(Business business, String query) {
        return api.get("/invoices" + query, business.token()).data();
    }

    private List<String> numbers(JsonNode page) {
        List<String> numbers = new ArrayList<>();
        page.get("content").forEach(invoice -> {
            String number = invoice.get("invoiceNumber").asText();
            numbers.add(number.substring(number.lastIndexOf('-') + 1));
        });
        return numbers;
    }
}
